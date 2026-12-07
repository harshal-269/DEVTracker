import axios from 'axios';

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  withCredentials: true,
  allowAbsoluteUrls: false,
  timeout: 15000,
});
let accessToken: string | null = null;
export function setAccessToken(token: string | null) { accessToken = token; }
api.interceptors.request.use(config => {
  if (accessToken) config.headers.set('Authorization', `Bearer ${accessToken}`);
  return config;
});
export async function getCsrfToken(): Promise<string> {
  const response = await api.get<{data: {token: string}}>('/auth/csrf');
  return response.data.data.token;
}
export async function postWithCsrf<T>(path: string, body?: unknown) {
  const token = await getCsrfToken();
  return api.post<T>(path, body, {headers: {'X-XSRF-TOKEN': token}});
}
