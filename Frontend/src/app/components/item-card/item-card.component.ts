import { Component, Input, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { LucideAngularModule, MapPin } from 'lucide-angular';
import { AuthService } from 'src/app/services/auth.service';
import { Item } from '../../models/item.model';

@Component({
  selector: 'app-item-card',
  standalone: true,
  imports: [CommonModule, LucideAngularModule],
  template: `
    <article
      tabindex="0"
      role="button"
      (click)="navigateToItem()"
      (keydown.enter)="navigateToItem()"
      (keydown.space)="$event.preventDefault(); navigateToItem()"
      class="group bg-white rounded-xl overflow-hidden border border-slate-200 hover:border-slate-300 hover:shadow-sm transition-colors duration-150 cursor-pointer flex flex-col h-full">
      <div class="relative aspect-[4/3] bg-slate-100 overflow-hidden">
        <img
          [src]="item.imageUrls && item.imageUrls.length > 0 ? item.imageUrls[0] : '/placeholder-item.svg'"
          [alt]="item.title"
          class="w-full h-full object-cover" />
        <span
          class="absolute top-3 left-3 px-2.5 py-1 rounded-md text-xs font-semibold tracking-tight"
          [ngClass]="item.condition === 'NEW' || item.condition === 'LIKE_NEW' || item.condition === 'EXCELLENT'
            ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
            : 'bg-white/95 text-slate-700 border border-slate-200'">
          {{ formatLabel(item.condition) }}
        </span>
      </div>

      <div class="p-4 flex flex-col flex-1">
        <div class="flex items-start justify-between gap-2 mb-1">
          <h3 class="text-base font-semibold text-slate-900 truncate group-hover:text-brand-700 transition-colors">
            {{ item.title }}
          </h3>
        </div>

        <p class="text-xs font-medium text-slate-500 mb-3">{{ formatLabel(item.category) }}</p>

        <div class="mt-auto pt-3 border-t border-slate-100 flex items-center justify-between gap-2">
          <div class="font-bold text-slate-900 tabular-nums text-sm">
            EGP {{ item.pricePerDay | number:'1.0-0' }}
            <span class="font-normal text-slate-500">/ {{ item.priceUnit.toLowerCase() }}</span>
          </div>
          <div class="flex items-center gap-1 text-xs text-slate-500 min-w-0">
            <lucide-icon [img]="MapPinIcon" class="w-3.5 h-3.5 shrink-0"></lucide-icon>
            <span class="truncate max-w-[110px]">{{ item.location }}</span>
          </div>
        </div>
      </div>
    </article>
  `
})
export class ItemCardComponent {
  @Input({ required: true }) item!: Item;
  private router = inject(Router);
  private authService = inject(AuthService);

  readonly MapPinIcon = MapPin;

  formatLabel(value?: string): string {
    if (!value) return '';
    return value
      .toLowerCase()
      .split('_')
      .map(part => part.charAt(0).toUpperCase() + part.slice(1))
      .join(' ');
  }

  navigateToItem() {
    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }
    this.router.navigate(['/item', this.item.id]);
  }
}
