<?php
declare(strict_types=1);

namespace App\Backend;

use Symfony\Component\HttpFoundation\RequestStack;
use Symfony\Component\Security\Core\Authentication\Token\Storage\TokenStorageInterface;
use Symfony\Component\Security\Core\Exception\CustomUserMessageAuthenticationException;
use Symfony\Contracts\Cache\CacheInterface;
use Symfony\Contracts\Cache\ItemInterface;
use Symfony\Contracts\HttpClient\Exception\ExceptionInterface;
use Symfony\Contracts\HttpClient\HttpClientInterface;

/** Gets the tokens. They stay on the server, in the session: the browser never sees them. */
final class KeycloakClient
{
    private const SESSION_KEY = 'keycloak_tokens';
    private const CACHE_KEY = 'keycloak_service_token';

    public function __construct(
        private HttpClientInterface $http,
        private RequestStack $requests,
        private TokenStorageInterface $users,
        private CacheInterface $cache,
        private string $keycloakUrl,
        private string $clientId,
        private string $clientSecret,
    ) {
    }

    /** @return array the claims of the access token (name, email, roles) */
    public function login(string $email, string $password): array
    {
        $tokens = $this->token(['grant_type' => 'password', 'username' => $email, 'password' => $password, 'scope' => 'openid']);
        $this->store($tokens);
        // No signature check here: the token comes directly from Keycloak. The gateway checks it on each call.
        $payload = strtr(explode('.', $tokens['access_token'])[1], '-_', '+/');

        return json_decode(base64_decode($payload), true, 512, JSON_THROW_ON_ERROR);
    }

    /** Token of the connected user. It lasts 5 minutes, then it is renewed. */
    public function userToken(): string
    {
        $tokens = $this->requests->getSession()->get(self::SESSION_KEY);
        if (!$tokens) {
            $this->expireSession();
        }
        if ($tokens['expires_at'] <= time()) {
            try {
                $tokens = $this->store($this->token(['grant_type' => 'refresh_token', 'refresh_token' => $tokens['refresh_token']]));
            } catch (BackendException $e) {
                if ($e->getCode() === 503) {
                    throw $e;
                }
                $this->expireSession();
            }
        }

        return $tokens['access_token'];
    }

    /** Token of the site itself, without any role: enough to read the jobs for visitors who are not connected. */
    public function serviceToken(): string
    {
        return $this->cache->get(self::CACHE_KEY, function (ItemInterface $item): string {
            $tokens = $this->token(['grant_type' => 'client_credentials']);
            $item->expiresAfter(max(1, $tokens['expires_in'] - 30));

            return $tokens['access_token'];
        });
    }

    public function forgetServiceToken(): void
    {
        $this->cache->delete(self::CACHE_KEY);
    }

    /** Disconnects the user, then Symfony shows the login page. */
    public function expireSession(): never
    {
        $this->requests->getSession()->remove(self::SESSION_KEY);
        $this->users->setToken(null);
        throw new CustomUserMessageAuthenticationException('Your session has expired. Please log in again.');
    }

    private function store(array $tokens): array
    {
        $kept = [
            'access_token' => $tokens['access_token'],
            'refresh_token' => $tokens['refresh_token'],
            'expires_at' => time() + $tokens['expires_in'] - 20,
        ];
        $this->requests->getSession()->set(self::SESSION_KEY, $kept);

        return $kept;
    }

    private function token(array $body): array
    {
        try {
            $response = $this->http->request('POST', $this->keycloakUrl.'/protocol/openid-connect/token', [
                'body' => $body + ['client_id' => $this->clientId, 'client_secret' => $this->clientSecret],
            ]);
            $status = $response->getStatusCode();
            if ($status === 200) {
                return $response->toArray();
            }
        } catch (ExceptionInterface $e) {
            throw new BackendException('Keycloak does not answer.', 503, $e);
        }
        // 400 or 401: wrong password or expired refresh token. Anything else: Keycloak is not ready.
        throw new BackendException('Keycloak refused the request.', \in_array($status, [400, 401], true) ? 401 : 503);
    }
}
