export interface PublicConfig {
  cityName: string;
}

export async function fetchConfig(): Promise<PublicConfig> {
  const response = await fetch('/api/v1/config');
  if (!response.ok) {
    throw new Error(`Config request failed with status ${response.status}`);
  }
  return (await response.json()) as PublicConfig;
}
