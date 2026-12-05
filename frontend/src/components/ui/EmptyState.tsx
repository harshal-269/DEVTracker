import {Inbox} from 'lucide-react';
import type {ReactNode} from 'react';
export function EmptyState({title,description,action}:{title:string;description:string;action?:ReactNode}) {return <div className="grid justify-items-center gap-3 px-4 py-10 text-center"><Inbox aria-hidden="true" className="size-8 text-muted-foreground"/><h3 className="font-semibold">{title}</h3><p className="max-w-sm text-muted-foreground">{description}</p>{action}</div>;}
