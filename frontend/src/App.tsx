import { useEffect,useState,lazy,Suspense } from 'react';
import { BrowserRouter, Link, Route, Routes, Navigate } from 'react-router-dom';
import { Toaster } from 'sonner';
import { useTheme } from './hooks/useTheme';
import ComponentPreview from './pages/ComponentPreview';
import LandingPage from './pages/LandingPage';
import HealthPreview from './pages/HealthPreview';
import AuthPages from './pages/AuthPages';
import PasswordRecovery from './pages/PasswordRecovery';
import Onboarding from './pages/Onboarding';
import { restore,logout,type User } from './api/auth';
import { setAccessToken } from './api/client';
const Dashboard=lazy(()=>import('./pages/Dashboard'));
import { queryClient } from './api/queryClient';
import { toast } from 'sonner';
export default function App(){const {resolvedTheme}=useTheme();const [user,setUser]=useState<User|null>(null);const [loading,setLoading]=useState(true);useEffect(()=>{let active=true;restore().then(u=>{if(active)setUser(u);}).catch(()=>{if(active)setAccessToken(null);}).finally(()=>{if(active)setLoading(false);});return ()=>{active=false;};},[]);useEffect(()=>{if(!user)return;let active=true;const id=window.setInterval(()=>{restore().then(u=>{if(active)setUser(u);}).catch(()=>{if(active){setAccessToken(null);queryClient.clear();setUser(null);}});},12*60*1000);return ()=>{active=false;window.clearInterval(id);};},[user]);const target=user?.onboardingCompleted?'/dashboard':'/onboarding';const wait=<main className="page-container py-16" role="status">Restoring session…</main>;return <BrowserRouter><Suspense fallback={wait}><Routes><Route path="/" element={<LandingPage/>}/><Route path="/components" element={<ComponentPreview/>}/><Route path="/health" element={<HealthPreview/>}/><Route path="/login" element={loading?wait:user?<Navigate to={target} replace/>:<AuthPages key="login" mode="login" onUser={setUser}/>}/><Route path="/forgot-password" element={loading?wait:user?<Navigate to={target} replace/>:<PasswordRecovery/>}/><Route path="/register" element={loading?wait:user?<Navigate to={target} replace/>:<AuthPages key="register" mode="register" onUser={setUser}/>}/><Route path="/auth/callback" element={loading?wait:user?<Navigate to={target} replace/>:<main className="page-container py-16"><h1>Unable to restore Google session</h1><Link to="/login">Return to sign in</Link></main>}/><Route path="/onboarding" element={loading?wait:!user?<Navigate to="/login" replace/>:user.onboardingCompleted?<Navigate to="/dashboard" replace/>:<Onboarding user={user} onUser={setUser}/>}/><Route path="/dashboard/*" element={loading?wait:!user?<Navigate to="/login" replace/>:!user.onboardingCompleted?<Navigate to="/onboarding" replace/>:<Dashboard user={user} onUser={setUser} onLogout={()=>{void logout().then(()=>{queryClient.clear();setUser(null);}).catch(()=>toast.error('Logout failed. Please retry.'));}}/>}/><Route path="*" element={<main className="page-container py-16"><h1>Page not found</h1><Link to="/">Return home</Link></main>}/></Routes></Suspense><Toaster theme={resolvedTheme} position="bottom-right" closeButton/></BrowserRouter>;}
