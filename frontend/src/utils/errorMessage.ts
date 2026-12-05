import { isAxiosError } from 'axios';

export function errorMessage(e:unknown){return isAxiosError(e) && typeof e.response?.data?.message==='string'?e.response.data.message:'Request failed. Check your connection and try again.';}
