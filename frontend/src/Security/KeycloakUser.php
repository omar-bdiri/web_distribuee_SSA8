<?php
declare(strict_types=1);

namespace App\Security;

use Symfony\Component\Security\Core\User\UserInterface;

/** The connected user, read from the Keycloak token. */
final class KeycloakUser implements UserInterface
{
    public function __construct(private string $email, private string $name, private array $roles)
    {
    }

    public static function fromClaims(array $claims, string $clientId): self
    {
        // candidate, company and admin (Keycloak) become ROLE_CANDIDATE, ROLE_COMPANY and ROLE_ADMIN
        $roles = array_map(fn (string $role) => 'ROLE_'.strtoupper($role), $claims['resource_access'][$clientId]['roles'] ?? []);

        return new self($claims['email'] ?? $claims['preferred_username'], $claims['name'] ?? $claims['preferred_username'], $roles);
    }

    public function getUserIdentifier(): string
    {
        return $this->email;
    }

    public function getName(): string
    {
        return $this->name;
    }

    public function getRoles(): array
    {
        return array_values(array_unique([...$this->roles, 'ROLE_USER']));
    }

    public function eraseCredentials(): void
    {
    }
}
