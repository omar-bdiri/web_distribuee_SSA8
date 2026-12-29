<?php
declare(strict_types=1);

namespace App\Security;

use App\Backend\BackendException;
use App\Backend\KeycloakClient;
use Symfony\Component\HttpFoundation\RedirectResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Generator\UrlGeneratorInterface;
use Symfony\Component\Security\Core\Authentication\Token\TokenInterface;
use Symfony\Component\Security\Core\Exception\BadCredentialsException;
use Symfony\Component\Security\Core\Exception\CustomUserMessageAuthenticationException;
use Symfony\Component\Security\Http\Authenticator\AbstractLoginFormAuthenticator;
use Symfony\Component\Security\Http\Authenticator\Passport\Badge\CsrfTokenBadge;
use Symfony\Component\Security\Http\Authenticator\Passport\Badge\UserBadge;
use Symfony\Component\Security\Http\Authenticator\Passport\Passport;
use Symfony\Component\Security\Http\Authenticator\Passport\SelfValidatingPassport;
use Symfony\Component\Security\Http\SecurityRequestAttributes;
use Symfony\Component\Security\Http\Util\TargetPathTrait;

/** The login form of the site, checked by Keycloak. */
final class KeycloakAuthenticator extends AbstractLoginFormAuthenticator
{
    use TargetPathTrait;

    public function __construct(private KeycloakClient $keycloak, private UrlGeneratorInterface $urls, private string $clientId)
    {
    }

    public function authenticate(Request $request): Passport
    {
        $email = trim($request->request->getString('email'));
        $password = $request->request->getString('password');
        $request->getSession()->set(SecurityRequestAttributes::LAST_USERNAME, $email);

        // Called after the CSRF check
        $load = function () use ($email, $password): KeycloakUser {
            try {
                return KeycloakUser::fromClaims($this->keycloak->login($email, $password), $this->clientId);
            } catch (BackendException $e) {
                throw $e->getCode() === 401
                    ? new BadCredentialsException()
                    : new CustomUserMessageAuthenticationException('The login service is not ready. Please try again in a moment.');
            }
        };

        return new SelfValidatingPassport(
            new UserBadge($email ?: 'unknown', $load),
            [new CsrfTokenBadge('authenticate', $request->request->getString('_csrf_token'))],
        );
    }

    public function onAuthenticationSuccess(Request $request, TokenInterface $token, string $firewallName): ?Response
    {
        return new RedirectResponse($this->getTargetPath($request->getSession(), $firewallName) ?? $this->urls->generate('app_home'));
    }

    protected function getLoginUrl(Request $request): string
    {
        return $this->urls->generate('app_login');
    }
}
