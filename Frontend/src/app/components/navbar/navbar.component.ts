import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { LucideAngularModule, Home, ClipboardList, LayoutDashboard, User, LogIn } from 'lucide-angular';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [LucideAngularModule],
  template: `
    <nav class="bg-white border-b border-slate-200 sticky top-0 z-50">
      <div class="max-w-7xl mx-auto px-4 sm:px-6">
        <div class="flex items-center justify-between h-16">
          <button type="button" (click)="navigate('/home')" class="flex items-center gap-2 focus-visible:outline-none">
            <img src="assets/agarlyblu.png" alt="Agarly" class="h-9 w-auto">
          </button>

          <div class="flex items-center gap-1 sm:gap-2">
            <button type="button" (click)="navigate('/home')"
              class="flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium text-slate-700 hover:text-brand-900 hover:bg-slate-100 transition-colors">
              <lucide-icon [img]="HomeIcon" class="w-4 h-4"></lucide-icon>
              <span class="hidden sm:inline">Home</span>
            </button>
            <button type="button" (click)="navigate('/requests')"
              class="flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium text-slate-700 hover:text-brand-900 hover:bg-slate-100 transition-colors">
              <lucide-icon [img]="ClipboardListIcon" class="w-4 h-4"></lucide-icon>
              <span class="hidden sm:inline">Requests</span>
            </button>
            <button type="button" (click)="navigate('/dashboard')"
              class="flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium text-slate-700 hover:text-brand-900 hover:bg-slate-100 transition-colors">
              <lucide-icon [img]="LayoutDashboardIcon" class="w-4 h-4"></lucide-icon>
              <span class="hidden sm:inline">Dashboard</span>
            </button>
            @if (authService.isLoggedIn()) {
              <button type="button" (click)="navigate('/profile')"
                class="flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium text-slate-700 hover:text-brand-900 hover:bg-slate-100 transition-colors">
                <lucide-icon [img]="UserIcon" class="w-4 h-4"></lucide-icon>
                <span class="hidden sm:inline">Profile</span>
              </button>
            } @else {
              <button type="button" (click)="navigate('/login')"
                class="ml-1 flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-semibold bg-brand-600 text-white hover:bg-brand-700 transition-colors">
                <lucide-icon [img]="LogInIcon" class="w-4 h-4"></lucide-icon>
                <span>Sign in</span>
              </button>
            }
          </div>
        </div>
      </div>
    </nav>
  `
})
export class NavbarComponent {
  authService = inject(AuthService);
  router = inject(Router);

  readonly HomeIcon = Home;
  readonly ClipboardListIcon = ClipboardList;
  readonly LayoutDashboardIcon = LayoutDashboard;
  readonly UserIcon = User;
  readonly LogInIcon = LogIn;

  navigate(path: string) {
    if (!this.authService.isLoggedIn() && path !== '/login' && path !== '/home') {
      this.router.navigate(['/login']);
    } else {
      this.router.navigate([path]);
    }
  }
}
