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

#[Route('/candidate'), IsGranted('ROLE_CANDIDATE')]
final class CandidateController extends AbstractController
{
    public function __construct(private GatewayClient $gateway)
    {
    }

    #[Route('/applications', name: 'candidate_applications', methods: ['GET'])]
    public function applications(): Response
    {
        $jobs = array_column($this->gateway->allJobs(), null, 'id');
        $applications = array_reverse($this->gateway->applications($this->candidateId()));

        return $this->render('candidate/applications.html.twig', ['applications' => $applications, 'jobs' => $jobs]);
    }

    #[Route('/jobs/{id}/apply', name: 'candidate_apply', requirements: ['id' => '\d+'], methods: ['GET', 'POST'])]
    public function apply(int $id, Request $request): Response
    {
        $job = $this->gateway->job($id);
        $letter = trim($request->request->getString('coverLetter'));

        if ($request->isMethod('POST')) {
            if (!$this->isCsrfTokenValid('apply'.$id, $request->request->getString('_token'))) {
                throw $this->createAccessDeniedException();
            }
            try {
                $this->gateway->apply($this->candidateId(), $id, $letter);
                $this->addFlash('success', 'Application submitted.');

                return $this->redirectToRoute('candidate_applications');
            } catch (BackendException $e) {
                $message = match (true) {
                    $e->getCode() === 409 && !$job['available'] => 'The job is not open.',
                    $e->getCode() === 409 => 'You have already applied to this job.',
                    $e->getCode() === 400 => 'Please write a cover letter (1000 characters at most).',
                    default => throw $e,
                };
                $this->addFlash('danger', $message);
            }
        }

        return $this->render('candidate/apply.html.twig', ['job' => $job, 'letter' => $letter]);
    }

    private function candidateId(): int
    {
        $candidate = $this->gateway->candidateByEmail($this->getUser()->getUserIdentifier());

        return $candidate['id'] ?? throw new BackendException('No candidate has this email.', 403);
    }
}
