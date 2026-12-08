import { api, postWithCsrf, setAccessToken } from './client';
export interface User { id:number; email:string; displayName:string; avatarUrl:string|null; role:string; authProvider:string; emailVerified:boolean; onboardingCompleted:boolean; }
export interface Challenge { challengeId:string; email:string; expiresIn:number; resendAfter:number; remainingResends:number; }
export interface Envelope<T> { success:boolean; message:string; data:T }
interface Session { accessToken:string; expiresIn:number; user:User }
export async function login(email:string,password:string){return (await postWithCsrf<Envelope<Session>>('/auth/login',{email,password})).data.data;}
export async function register(displayName:string,email:string,password:string){return (await postWithCsrf<Envelope<Challenge>>('/auth/register',{displayName,email,password})).data.data;}
export async function verify(challengeId:string,otp:string){return (await postWithCsrf<Envelope<Session>>('/auth/verify-email',{challengeId,otp})).data.data;}
export async function resend(challengeId:string){return (await postWithCsrf<Envelope<Challenge>>('/auth/resend-otp',{challengeId})).data.data;}
let pending:Promise<User>|null=null;
export function restore(){if(!pending){pending=(async()=>{const r=await postWithCsrf<Envelope<{accessToken:string}>>('/auth/refresh');setAccessToken(r.data.data.accessToken);return (await api.get<Envelope<User>>('/auth/me')).data.data;})().finally(()=>{pending=null;});}return pending;}
export async function logout(){if(pending)await pending.catch(()=>undefined);await postWithCsrf('/auth/logout');setAccessToken(null);}
export function googleLogin(){const base=api.defaults.baseURL || 'http://localhost:8080/api';window.location.assign(base.replace(/\/api\/?$/,'')+'/oauth2/authorization/google');}

export function githubLogin(){const base=api.defaults.baseURL || 'http://localhost:8080/api';window.location.assign(base.replace(/\/api\/?$/,'')+'/oauth2/authorization/github');}
