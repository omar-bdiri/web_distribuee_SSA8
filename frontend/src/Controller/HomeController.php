<?php
declare(strict_types=1);

namespace App\Controller;

use App\Backend\GatewayClient;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

final class HomeController extends AbstractController
{
    #[Route('/', name: 'app_home', methods: ['GET'])]
    public function index(Request $request, GatewayClient $gateway): Response
    {
        $q = trim($request->query->getString('q'));

        return $this->render('home/index.html.twig', ['jobs' => $gateway->openJobs($q), 'q' => $q]);
    }

    #[Route('/jobs/{id}', name: 'app_job_show', requirements: ['id' => '\d+'], methods: ['GET'])]
    public function show(int $id, GatewayClient $gateway): Response
    {
        return $this->render('home/show.html.twig', ['job' => $gateway->job($id)]);
    }
}
