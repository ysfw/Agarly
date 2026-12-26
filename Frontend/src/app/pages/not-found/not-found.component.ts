import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { LucideAngularModule, Home, ArrowLeft } from 'lucide-angular';
import { AuthService } from '../../services/auth.service';
import { NavbarComponent } from '../../components/navbar/navbar.component';
import { NavbarLoggedInComponent } from '../../components/navbar-logged-in/navbar-logged-in.component';

@Component({
  selector: 'app-not-found',
  standalone: true,
  imports: [LucideAngularModule, RouterLink, NavbarComponent, NavbarLoggedInComponent],
  template: `
    <div class="min-h-screen w-full bg-surface flex flex-col">
      @if (auth()) {
      <app-navbar-logged-in></app-navbar-logged-in>
      } @else {
      <app-navbar></app-navbar>
      }

      <main class="flex-1 max-w-lg mx-auto px-4 py-16 flex flex-col items-center justify-center text-center">
        <p class="text-6xl sm:text-7xl font-extrabold text-brand-900 tracking-tight tabular-nums mb-3">404</p>
        <h1 class="text-2xl font-bold text-slate-900 mb-2">Page not found</h1>
        <p class="text-sm text-slate-500 mb-8 max-w-sm leading-relaxed">
          The page you are looking for does not exist or may have moved.
        </p>

        <div class="flex flex-col sm:flex-row gap-3 w-full sm:w-auto">
          <button type="button" (click)="goBack()"
            class="inline-flex items-center justify-center gap-2 px-5 py-2.5 bg-white border border-slate-300 text-slate-700 rounded-lg text-sm font-semibold hover:bg-slate-50 transition-colors">
            <lucide-icon [img]="ArrowLeftIcon" class="w-4 h-4"></lucide-icon>
            <span>Go back</span>
          </button>

          <button type="button" (click)="goHome()"
            class="inline-flex items-center justify-center gap-2 px-5 py-2.5 bg-brand-600 text-white rounded-lg text-sm font-semibold hover:bg-brand-700 transition-colors">
            <lucide-icon [img]="HomeIcon" class="w-4 h-4"></lucide-icon>
            <span>Back to home</span>
          </button>
        </div>

        <p class="mt-8 text-xs text-slate-500">
          Need help?
          <a routerLink="/support" class="text-brand-600 font-semibold hover:underline ml-1">Contact support</a>
        </p>
      </main>
    </div>
  `
})
export class NotFoundComponent {
  readonly HomeIcon = Home;
  readonly ArrowLeftIcon = ArrowLeft;

  private router = inject(Router);
  auth = inject(AuthService).isLoggedIn;

  goBack(): void {
    window.history.back();
  }

  goHome(): void {
    this.router.navigate(['/home']);
  }
}
