import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { LucideAngularModule, Mail, X } from 'lucide-angular';
import { AuthService } from '../../services/auth.service';

@Component({
    selector: 'app-verification-banner',
    standalone: true,
    imports: [CommonModule, LucideAngularModule],
    template: `
    @if (authService.isLoggedIn() && !authService.isVerified() && !isDismissed) {
      <div class="bg-amber-50 border-b border-amber-200 text-amber-950 px-4 sm:px-6 py-2.5">
        <div class="max-w-7xl mx-auto flex items-center justify-between gap-4">
          <div class="flex items-center gap-2.5 flex-1 min-w-0">
            <lucide-icon [img]="MailIcon" class="w-4 h-4 text-amber-700 shrink-0"></lucide-icon>
            <p class="text-xs sm:text-sm text-amber-900 truncate">
              <strong class="font-semibold">Verify your email</strong> &mdash; confirm the 6-digit code to unlock the Verified badge.
            </p>
          </div>

          <div class="flex items-center gap-2 shrink-0">
            <button type="button" (click)="verifyNow()"
              class="px-3 py-1.5 bg-amber-600 text-white rounded-lg font-semibold text-xs hover:bg-amber-700 transition-colors">
              Verify now
            </button>
            <button type="button" (click)="dismiss()" aria-label="Dismiss verification notice"
              class="p-1.5 text-amber-700 hover:bg-amber-100 rounded-lg transition-colors">
              <lucide-icon [img]="XIcon" class="w-4 h-4"></lucide-icon>
            </button>
          </div>
        </div>
      </div>
    }
  `,
    styles: []
})
export class VerificationBannerComponent {
    readonly MailIcon = Mail;
    readonly XIcon = X;

    authService = inject(AuthService);
    router = inject(Router);

    isDismissed = false;

    verifyNow(): void {
        this.router.navigate(['/verify-email']);
    }

    dismiss(): void {
        this.isDismissed = true;
    }
}
