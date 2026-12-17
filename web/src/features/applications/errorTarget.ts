/** The id of the control that fixes an error, from the name the API gives the error. */
export const errorTargetId = (key: string) =>
  `input-${key.replace(/^suggestions\./, '').replace('.', '-')}`;
