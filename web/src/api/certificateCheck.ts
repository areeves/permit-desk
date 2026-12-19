import type { Extracted } from './draftSuggestions';
import { apiRequest } from './http';

/** What the model read off the certificate. A null value is one it could not find. */
export interface CertificateDetails {
  insuredName: Extracted<string> | null;
  coverageAmount: Extracted<number> | null;
  validFrom: Extracted<string> | null;
  validUntil: Extracted<string> | null;
}

/** A thing to look at, worked out by the server. The message may repeat words from the file. */
export interface CertificateFlag {
  code: string;
  message: string;
}

export interface CertificateCheck {
  /** NONE before a certificate is uploaded. UNREADABLE means the file has no text to read. */
  status: 'NONE' | 'PENDING' | 'DONE' | 'FAILED' | 'UNREADABLE';
  details: CertificateDetails | null;
  flags: CertificateFlag[];
}

const applicantUrl = (applicationId: number) =>
  `/api/v1/applications/${applicationId}/certificate-check`;

export const getCertificateCheck = (applicationId: number) =>
  apiRequest<CertificateCheck>('GET', applicantUrl(applicationId));
export const repeatCertificateCheck = (applicationId: number) =>
  apiRequest<CertificateCheck>('POST', applicantUrl(applicationId));
export const getCoordinatorCertificateCheck = (applicationId: number) =>
  apiRequest<CertificateCheck>(
    'GET',
    `/api/v1/coordinator/applications/${applicationId}/certificate-check`,
  );

/** Poll while the worker is busy. */
export const pollWhilePending = (status: CertificateCheck['status'] | undefined) =>
  status === 'PENDING' ? 2000 : false;
