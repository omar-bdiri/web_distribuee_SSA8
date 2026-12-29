<?php
declare(strict_types=1);

namespace App\EventListener;

use App\Backend\BackendException;
use Symfony\Component\EventDispatcher\Attribute\AsEventListener;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\HttpKernel\Event\ExceptionEvent;
use Twig\Environment;

/** Shows a clear page when a microservice is stopped or refuses the request. */
#[AsEventListener]
final class BackendExceptionListener
{
    public function __construct(private Environment $twig)
    {
    }

    public function __invoke(ExceptionEvent $event): void
    {
        $e = $event->getThrowable();
        if (!$e instanceof BackendException) {
            return;
        }
        [$status, $title, $text] = match ($e->getCode()) {
            403 => [403, 'Access denied', 'Your account does not have the right to do this.'],
            404 => [404, 'Not found', 'This page or this job does not exist.'],
            default => [503, 'Service not available', 'One of the services is starting or stopped. Please try again in a moment.'],
        };
        $event->setResponse(new Response($this->twig->render('error/backend.html.twig', compact('title', 'text')), $status));
    }
}
