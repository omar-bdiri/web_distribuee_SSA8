<?php
declare(strict_types=1);

namespace App\Controller;

use App\Backend\GatewayClient;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Symfony\Component\Security\Http\Attribute\IsGranted;

#[Route('/admin'), IsGranted('ROLE_ADMIN')]
final class AdminController extends AbstractController
{
    #[Route('', name: 'admin_dashboard', methods: ['GET'])]
    public function index(GatewayClient $gateway): Response
    {
        return $this->render('admin/index.html.twig', [
            'counts' => [
                'candidates' => \count($gateway->candidates()),
                'jobs' => \count($gateway->allJobs()),
                'categories' => \count($gateway->categories()),
                'applications' => \count($gateway->applications()),
            ],
            'services' => $gateway->services(),
        ]);
    }
}
