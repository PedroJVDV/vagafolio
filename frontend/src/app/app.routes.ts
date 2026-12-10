import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { adminGuard } from './core/guards/admin.guard';
import { guestGuard } from './core/guards/guest.guard';
import { LoginPageComponent } from './features/auth/login-page.component';
import { RegisterPageComponent } from './features/auth/register-page.component';
import { JobsDashboardComponent } from './features/jobs/jobs-dashboard.component';
import { JobDetailsComponent } from './features/jobs/job-details.component';
import { ResumePageComponent } from './features/resume/resume-page.component';
import { AgentPageComponent } from './features/agent/agent-page.component';
import { EmailConfigPageComponent } from './features/integrations/email-config-page.component';
import { AdminApisPageComponent } from './features/admin/admin-apis-page.component';

export const routes: Routes = [
  { path: 'login', component: LoginPageComponent, canActivate: [guestGuard] },
  { path: 'register', component: RegisterPageComponent, canActivate: [guestGuard] },
  { path: 'jobs', component: JobsDashboardComponent, canActivate: [authGuard] },
  { path: 'jobs/:id', component: JobDetailsComponent, canActivate: [authGuard] },
  { path: 'resume', component: ResumePageComponent, canActivate: [authGuard] },
  { path: 'agent', component: AgentPageComponent, canActivate: [authGuard] },
  { path: 'integrations/email', component: EmailConfigPageComponent, canActivate: [authGuard] },
  { path: 'admin/apis', component: AdminApisPageComponent, canActivate: [adminGuard] },
  { path: '', redirectTo: 'jobs', pathMatch: 'full' },
  { path: '**', redirectTo: 'jobs' }
];
