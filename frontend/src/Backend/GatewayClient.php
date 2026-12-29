<?php
declare(strict_types=1);

namespace App\Backend;

use Symfony\Contracts\HttpClient\Exception\ExceptionInterface;
use Symfony\Contracts\HttpClient\HttpClientInterface;

/** All the data of the site comes from here: the site has no database. */
final class GatewayClient
{
    public function __construct(
        private HttpClientInterface $http,
        private KeycloakClient $keycloak,
        private string $gatewayUrl,
        private string $eurekaUrl,
    ) {
    }

    // ---- Job ----

    /** Open jobs, for every visitor. */
    public function openJobs(string $search = ''): array
    {
        $jobs = $this->asSite('/jobs', ['available' => 'true']);
        if ($search === '') {
            return $jobs;
        }

        return array_values(array_filter($jobs, fn (array $job) => mb_stripos($job['name'].' '.$job['description'], $search) !== false));
    }

    public function job(int $id): array
    {
        return $this->asSite('/jobs/'.$id);
    }

    public function allJobs(): array
    {
        return $this->asUser('GET', '/jobs');
    }

    public function categories(): array
    {
        return $this->asUser('GET', '/api/categories');
    }

    public function createJob(array $job): array
    {
        return $this->asUser('POST', '/jobs', $job);
    }

    // ---- Candidat ----

    public function candidates(): array
    {
        return $this->asUser('GET', '/candidat');
    }

    /** The Keycloak account and the candidate have the same email. */
    public function candidateByEmail(string $email): ?array
    {
        foreach ($this->candidates() as $candidate) {
            if (strcasecmp($candidate['email'], $email) === 0) {
                return $candidate;
            }
        }

        return null;
    }

    // ---- Candidature ----

    public function applications(?int $candidateId = null): array
    {
        return $this->asUser('GET', '/mic3/candidature/applications', query: $candidateId ? ['candidateId' => $candidateId] : []);
    }

    public function apply(int $candidateId, int $jobId, string $motivation): array
    {
        return $this->asUser('POST', '/mic3/candidature/applications', compact('candidateId', 'jobId', 'motivation'));
    }

    // ---- Eureka ----

    /** @return array<string, bool> name of the service => at least one instance is UP */
    public function services(): array
    {
        $apps = $this->send('GET', $this->eurekaUrl.'/eureka/apps', null)['applications']['application'] ?? [];
        $services = [];
        foreach ($apps as $app) {
            $services[$app['name']] = \in_array('UP', array_column($app['instance'], 'status'), true);
        }
        ksort($services);

        return $services;
    }

    // ---- HTTP ----

    private function asSite(string $path, array $query = []): array
    {
        try {
            return $this->send('GET', $this->gatewayUrl.$path, $this->keycloak->serviceToken(), null, $query);
        } catch (BackendException $e) {
            if ($e->getCode() !== 401) {
                throw $e;
            }
        }
        // Keycloak was recreated since the token was kept: ask for a new one, once
        $this->keycloak->forgetServiceToken();

        return $this->send('GET', $this->gatewayUrl.$path, $this->keycloak->serviceToken(), null, $query);
    }

    private function asUser(string $method, string $path, ?array $json = null, array $query = []): array
    {
        $token = $this->keycloak->userToken();
        try {
            return $this->send($method, $this->gatewayUrl.$path, $token, $json, $query);
        } catch (BackendException $e) {
            if ($e->getCode() === 401) {
                $this->keycloak->expireSession();
            }
            throw $e;
        }
    }

    private function send(string $method, string $url, ?string $token, ?array $json = null, array $query = []): array
    {
        $options = ['headers' => ['Accept' => 'application/json'], 'query' => $query];
        if ($token !== null) {
            $options['auth_bearer'] = $token;
        }
        if ($json !== null) {
            $options['json'] = $json;
        }
        try {
            $response = $this->http->request($method, $url, $options);
            $status = $response->getStatusCode();
            if ($status < 300) {
                $data = $response->toArray();
                // Backup answer of the gateway when Candidat is stopped: status 200, but no real data
                if ($data['degraded'] ?? false) {
                    throw new BackendException((string) $data['message'], 503);
                }

                return $data;
            }
            $problem = json_decode($response->getContent(false), true);
        } catch (ExceptionInterface $e) {
            throw new BackendException('The service does not answer.', 503, $e);
        }
        throw new BackendException((string) ($problem['detail'] ?? 'The service refused the request.'), $status);
    }
}
