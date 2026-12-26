import { Component, Input, Output, EventEmitter } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-alert-modal',
  standalone: true,
  imports: [CommonModule],
  template: `
    @if (isOpen) {
      <div role="dialog" aria-modal="true" [attr.aria-label]="title"
           class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
           (click)="onBackdropClick()">
        <div class="bg-white border border-slate-200 rounded-xl shadow-xl max-w-sm w-full overflow-hidden"
             (click)="$event.stopPropagation()">
          <div class="px-5 pt-5 pb-2">
            <h3 class="text-base font-bold text-slate-900">{{ title }}</h3>
          </div>

          <div class="px-5 pb-5">
            <p class="text-sm text-slate-600 leading-relaxed">{{ message }}</p>
          </div>

          <div class="px-5 py-3.5 bg-slate-50 border-t border-slate-200 flex justify-end gap-2.5">
            @if (showCancel) {
              <button type="button" (click)="onCancel()"
                      class="px-4 py-2 text-sm text-slate-700 bg-white border border-slate-300 rounded-lg hover:bg-slate-50 transition-colors font-semibold">
                {{ cancelText }}
              </button>
            }
            <button type="button" (click)="onConfirm()"
                    class="px-4 py-2 text-sm text-white bg-brand-600 rounded-lg hover:bg-brand-700 transition-colors font-semibold">
              {{ confirmText }}
            </button>
          </div>
        </div>
      </div>
    }
  `,
  styles: []
})
export class AlertModalComponent {
  @Input() isOpen = false;
  @Input() title = 'Alert';
  @Input() message = '';
  @Input() confirmText = 'OK';
  @Input() cancelText = 'Cancel';
  @Input() showCancel = false;
  @Output() confirm = new EventEmitter<void>();
  @Output() cancel = new EventEmitter<void>();
  @Output() close = new EventEmitter<void>();

  onConfirm() {
    this.confirm.emit();
    this.close.emit();
  }

  onCancel() {
    this.cancel.emit();
    this.close.emit();
  }

  onBackdropClick() {
    if (this.showCancel) {
      this.onCancel();
      return;
    }
    this.close.emit();
  }
}
