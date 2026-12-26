import { Injectable, inject } from '@angular/core';
import { CanActivate, Router, ActivatedRouteSnapshot } from '@angular/router';
import { AuthService } from './auth.service';
import { AdminService } from './admin.service';

@Injectable({
    providedIn: 'root'
})
export class GuestGuard implements CanActivate {
    private authService = inject(AuthService);
    private adminService = inject(AdminService);
    private router = inject(Router);

    canActivate(route: ActivatedRouteSnapshot): boolean {
        const userAuth = this.authService.isAuthenticated();
        const adminAuth = this.adminService.isAuthenticated();


        // Check regular user authentication first (more common case)
        if (userAuth) {
            this.router.navigate(['/home'], { skipLocationChange: false, replaceUrl: true });
            return false;
        }

        // Then check admin authentication
        if (adminAuth) {
            this.router.navigate(['/admin-dashboard'], { skipLocationChange: false, replaceUrl: true });
            return false;
        }

        return true;
    }
}
