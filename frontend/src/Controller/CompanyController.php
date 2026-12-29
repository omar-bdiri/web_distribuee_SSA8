<?php
declare(strict_types=1);

namespace App\Controller;

use App\Backend\BackendException;
use App\Backend\GatewayClient;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Symfony\Component\Security\Http\Attribute\IsGranted;

#[Route('/company'), IsGranted('ROLE_COMPANY')]
final class CompanyController extends AbstractController
{
    public function __construct(private GatewayClient $gateway)
    {
    }

    #[Route('/jobs', name: 'company_jobs', methods: ['GET'])]
    public function jobs(): Response
    {
        return $this->render('company/jobs.html.twig', [
            'jobs' => $this->gateway->allJobs(),
            'counts' => array_count_values(array_column($this->gateway->applications(), 'jobId')),
        ]);
    }

    #[Route('/jobs/new', name: 'company_job_new', methods: ['GET', 'POST'])]
    public function new(Request $request): Response
    {
        $form = $request->request;
        $job = [
            'name' => trim($form->getString('title')),
            'description' => trim($form->getString('description')),
            'categoryId' => $form->getInt('category'),
            'available' => $form->getBoolean('published'),
            'date' => date('Y-m-d'),
        ];

        if ($request->isMethod('POST')) {
            if (!$this->isCsrfTokenValid('new-job', $form->getString('_token'))) {
                throw $this->createAccessDeniedException();
            }
            try {
                $this->gateway->createJob($job);
                $this->addFlash('success', 'Job created.');

                return $this->redirectToRoute('company_jobs');
            } catch (BackendException $e) {
                if (!\in_array($e->getCode(), [400, 404], true)) {
                    throw $e;
                }
                $this->addFlash('danger', 'Please check the form: title (100 characters at most), description (1000 at most) and category.');
            }
        }

        return $this->render('company/new.html.twig', ['job' => $job, 'categories' => $this->gateway->categories()]);
    }
}
