import { Component, inject, OnDestroy, OnInit } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { LucideAngularModule, Home, ClipboardList, LayoutDashboard, User, LogOut } from 'lucide-angular';
import { EventService } from '../../services/event-service';
import { AuthService } from '../../services/auth.service';
import { Subscription } from 'rxjs';
import { ModalService } from '../../services/modal.service';

@Component({
  selector: 'app-navbar-logged-in',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, LucideAngularModule],
  template: `
    <nav class="bg-white border-b border-slate-200 sticky top-0 z-50">
      <div class="max-w-7xl mx-auto px-4 sm:px-6">
        <div class="flex items-center justify-between h-16">
          <a routerLink="/home" class="flex items-center gap-2">
            <img src="assets/agarlyblu.png" alt="Agarly" class="h-9 w-auto">
          </a>

          <div class="flex items-center gap-1 sm:gap-2">
            <a routerLink="/home"
              routerLinkActive="bg-brand-50 text-brand-700"
              [routerLinkActiveOptions]="{ exact: true }"
              class="flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium text-slate-700 hover:text-brand-900 hover:bg-slate-100 transition-colors">
              <lucide-icon [img]="HomeIcon" class="w-4 h-4"></lucide-icon>
              <span class="hidden sm:inline">Home</span>
            </a>

            <a routerLink="/requests"
              routerLinkActive="bg-brand-50 text-brand-700"
              class="flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium text-slate-700 hover:text-brand-900 hover:bg-slate-100 transition-colors">
              <lucide-icon [img]="ClipboardListIcon" class="w-4 h-4"></lucide-icon>
              <span class="hidden sm:inline">Requests</span>
            </a>

            <a routerLink="/dashboard"
              routerLinkActive="bg-brand-50 text-brand-700"
              class="flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium text-slate-700 hover:text-brand-900 hover:bg-slate-100 transition-colors">
              <lucide-icon [img]="LayoutDashboardIcon" class="w-4 h-4"></lucide-icon>
              <span class="hidden sm:inline">Dashboard</span>
            </a>

            <a routerLink="/profile"
              routerLinkActive="bg-brand-50 text-brand-700"
              class="flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium text-slate-700 hover:text-brand-900 hover:bg-slate-100 transition-colors duration-150">
              <lucide-icon [img]="UserIcon" class="w-4 h-4"></lucide-icon>
              <span class="hidden sm:inline">Profile</span>
            </a>

            <button type="button" (click)="logout()" aria-label="Log out"
              class="ml-1 flex items-center gap-1.5 px-3 py-2 rounded-lg text-sm font-medium text-slate-600 hover:text-red-700 hover:bg-red-50 transition-colors duration-150">
              <lucide-icon [img]="LogOutIcon" class="w-4 h-4"></lucide-icon>
              <span class="hidden md:inline">Log out</span>
            </button>
          </div>
        </div>
      </div>
    </nav>
  `
})
export class NavbarLoggedInComponent implements OnInit, OnDestroy {
  readonly HomeIcon = Home;
  readonly ClipboardListIcon = ClipboardList;
  readonly LayoutDashboardIcon = LayoutDashboard;
  readonly UserIcon = User;
  readonly LogOutIcon = LogOut;

  private eventService = inject(EventService);
  private authService = inject(AuthService);
  public modalService = inject(ModalService);
  private sseSubscription?: Subscription;

  modalState$ = this.modalService.modalState$;

  ngOnInit() {
    this.subscribeToEvents();
  }

  private subscribeToEvents() {
    this.sseSubscription = this.eventService.getEvents().subscribe({
      next: (event) => {
        if (event.type !== 'Banned') {
          return;
        }
        const username = this.resolveCurrentUsername();
        if (username && event.to && event.to.includes(username)) {
          this.modalService.alert(
            'Your account has been banned by an administrator. You will be logged out.',
            'Account Banned'
          ).then(() => {
            this.authService.logout();
          });
        }
      },
      error: () => {
        // SSE reconnect is handled by EventService
      }
    });
  }

  private resolveCurrentUsername(): string | null {
    const currentUser = localStorage.getItem('currentUser');
    if (currentUser) {
      try {
        const userData = JSON.parse(currentUser);
        if (userData?.username) return userData.username;
      } catch {
        // Ignore malformed localStorage entry
      }
    }

    const storedUsername = localStorage.getItem('username');
    if (storedUsername) return storedUsername;

    const token = this.authService.getToken();
    if (token) {
      try {
        const payload = JSON.parse(atob(token.split('.')[1]));
        return payload.sub || payload.username || null;
      } catch {
        return null;
      }
    }
    return null;
  }

  ngOnDestroy() {
    this.sseSubscription?.unsubscribe();
  }

  async logout() {
    const confirmed = await this.modalService.show({
      title: 'Log out?',
      message: 'Are you sure you want to log out of your account?',
      confirmText: 'Log out',
      cancelText: 'Cancel',
      showCancel: true,
    });
    if (confirmed) {
      this.authService.logout();
    }
  }
}
