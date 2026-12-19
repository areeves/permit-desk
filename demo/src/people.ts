/** The seeded demo accounts, see docs/features/sign-in.md. */
export const accounts = {
  applicant: 'applicant@example.com',
  /** Used only to warm up the model, so the main applicant's list stays clean. */
  rehearsal: 'applicant2@example.com',
  coordinator: 'coordinator@example.com',
} as const;

/** A reviewer signs in with their department's name, for example `police@example.com`. */
export const reviewerEmail = (department: string) => `${department.toLowerCase()}@example.com`;

/** The fictional organizer who applies. */
export const organizer = {
  name: 'Harvest Fair Committee',
  email: 'committee@example.org',
  phone: '555-0142',
};
