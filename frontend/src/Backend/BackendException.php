<?php
declare(strict_types=1);

namespace App\Backend;

/** A microservice refused the request or did not answer. The code is the HTTP status (503 when there is no answer). */
final class BackendException extends \RuntimeException
{
}
