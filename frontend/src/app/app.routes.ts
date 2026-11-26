import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { adminGuard } from './core/guards/admin.guard';
import { LoginPageComponent } from './features/auth/login-page.component';
import { RegisterPageComponent } from './features/auth/register-page.component';
import { JobsDashboardComponent } from './features/jobs/jobs-dashboard.component';
import { ResumePageComponent } from './features/resume/resume-page.component';
import { AgentPageComponent } from './features/agent/agent-page.component';
import { EmailConfigPageComponent } from './features/integrations/email-config-page.component';
import { AdminApisPageComponent } from './features/admin/admin-apis-page.component';

export const routes: Routes = [
  { path: 'login', component: LoginPageComponent },
  { path: 'register', component: RegisterPageComponent },
  { path: 'jobs', component: JobsDashboardComponent, canActivate: [authGuard] },
  { path: 'resume', component: ResumePageComponent, canActivate: [authGuard] },
  { path: 'agent', component: AgentPageComponent, canActivate: [authGuard] },
  { path: 'integrations/email', component: EmailConfigPageComponent, canActivate: [authGuard] },
  { path: 'admin/apis', component: AdminApisPageComponent, canActivate: [adminGuard] },
  { path: '', redirectTo: 'jobs', pathMatch: 'full' },
  { path: '**', redirectTo: 'jobs' }
];
