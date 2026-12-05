import { useQuery } from '@tanstack/react-query';
import { api } from '../api/client';
import { Button, Card, Skeleton } from '../components/ui';
export default function HealthPreview() {
 const health = useQuery({queryKey:['health'],queryFn: async()=> (await api.get<{status:string}>('/health')).data});
 return <main className="page-container py-8"><h1 className="text-2xl mb-5">Backend connection</h1><Card>{health.isPending ? <Skeleton className="h-6 w-40"/> : health.isError ? <p role="alert" className="text-destructive">Backend unavailable. Check port 8080 and CORS.</p> : <p>Backend status: {health.data.status}</p>}<div className="mt-4"><Button loading={health.isFetching} onClick={()=>void health.refetch()}>Check again</Button></div></Card></main>;
}
