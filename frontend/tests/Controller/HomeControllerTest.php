<?php
declare(strict_types=1);

namespace App\Tests\Controller;

use Symfony\Bundle\FrameworkBundle\KernelBrowser;
use Symfony\Bundle\FrameworkBundle\Test\WebTestCase;
use Symfony\Component\HttpClient\MockHttpClient;
use Symfony\Component\HttpClient\Response\MockResponse;

/** The site without its backend: Keycloak and the gateway are simulated. */
final class HomeControllerTest extends WebTestCase
{
    private const JOB = ['id' => 1, 'name' => 'Java Developer', 'description' => 'Spring Boot', 'available' => true, 'date' => '2026-09-01', 'category' => ['id' => 1, 'name' => 'Software']];

    public function testVisitorSeesTheOpenJobs(): void
    {
        $this->site(200, [self::JOB])->request('GET', '/');
        self::assertResponseIsSuccessful();
        self::assertSelectorTextContains('.cards h2', 'Java Developer');
    }

    public function testSearchWithoutResult(): void
    {
        $this->site(200, [self::JOB])->request('GET', '/?q=python');
        self::assertSelectorTextContains('.cards', 'No published jobs found');
    }

    public function testStoppedServiceShowsAClearPage(): void
    {
        $this->site(503, [])->request('GET', '/');
        self::assertResponseStatusCodeSame(503);
        self::assertSelectorTextContains('h1', 'Service not available');
    }

    public function testBackupAnswerOfTheGatewayIsNotRealData(): void
    {
        $this->site(200, ['message' => 'Service temporairement indisponible', 'degraded' => true])->request('GET', '/');
        self::assertResponseStatusCodeSame(503);
    }

    public function testPrivatePagesAskForALogin(): void
    {
        $client = $this->site(200, []);
        foreach (['/admin', '/company/jobs', '/candidate/applications'] as $page) {
            $client->request('GET', $page);
            self::assertResponseRedirects('/login');
        }
    }

    public function testWrongPassword(): void
    {
        $client = $this->site(200, [], 401);
        $client->request('GET', '/login');
        $client->submitForm('Login', ['email' => 'candidate@jobboard.local', 'password' => 'wrong']);
        $client->followRedirect();
        self::assertSelectorTextContains('.danger', 'Invalid credentials.');
    }

    private function site(int $status, array $body, int $keycloakStatus = 200): KernelBrowser
    {
        $client = static::createClient();
        $client->disableReboot();
        static::getContainer()->set('http_client', new MockHttpClient(fn (string $method, string $url) => str_contains($url, '/openid-connect/token')
            ? new MockResponse('{"access_token":"a.b.c","expires_in":300}', ['http_code' => $keycloakStatus])
            : new MockResponse(json_encode($body), ['http_code' => $status])));

        return $client;
    }
}
