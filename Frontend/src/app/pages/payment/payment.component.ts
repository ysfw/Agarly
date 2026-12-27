import { Component, inject, OnInit, signal, computed } from '@angular/core';
import { Router, ActivatedRoute } from '@angular/router';
import { Location, CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { LucideAngularModule, ArrowLeft, CreditCard, Lock, Wallet, Check, Smartphone, Store } from 'lucide-angular';
import { PaymentApiService, InitiatePaymentRequest, InitiatePaymentResponse } from '../../services/payment-api.service';
import { UserService } from '../../services/user.service';
import { ModalService } from '../../services/modal.service';
import { NavbarLoggedInComponent } from '../../components/navbar-logged-in/navbar-logged-in.component';

type PaymentMethodType = 'CARD' | 'WALLET' | 'FAWRY' | 'INTERNAL_WALLET';

@Component({
  selector: 'app-payment',
  standalone: true,
  imports: [FormsModule, LucideAngularModule, CommonModule, NavbarLoggedInComponent],
  templateUrl: './payment.component.html',
  styleUrl: './payment.component.css'
})
export class PaymentComponent implements OnInit {
  // Icons
  readonly ArrowLeftIcon = ArrowLeft;
  readonly CreditCardIcon = CreditCard;
  readonly LockIcon = Lock;
  readonly WalletIcon = Wallet;
  readonly CheckIcon = Check;
  readonly SmartphoneIcon = Smartphone;
  readonly StoreIcon = Store;

  // Injected services
  router = inject(Router);
  route = inject(ActivatedRoute);
  location = inject(Location);
  paymentService = inject(PaymentApiService);
  sanitizer = inject(DomSanitizer);
  modalService = inject(ModalService);
  userService = inject(UserService);

  // State
  selectedPaymentMethod = signal<PaymentMethodType>('CARD');
  isProcessing = signal(false);
  errorMessage = signal('');
  successMessage = signal('');

  // Fawry result
  fawryReference = signal<string | null>(null);

  // Wallet phone number
  walletPhoneNumber = signal('');

  // Wallet Balance
  walletBalance = signal<number>(0);

  // Paymob iframe
  showPaymobIframe = signal(false);
  paymobIframeUrl = signal<SafeResourceUrl | null>(null);

  // Booking ID (from navigation state)
  bookingId: number | null = null;

  // Rental summary - populated from route state
  rentalSummary = {
    itemName: 'Item',
    itemImage: '/placeholder-item.svg',
    duration: '1 day',
    rentalFee: 0,
    serviceFee: 0,
    securityDeposit: 0
  };

  totalAmount = computed(() =>
    this.rentalSummary.rentalFee + this.rentalSummary.serviceFee + this.rentalSummary.securityDeposit
  );

  ngOnInit() {
    // Load booking data from router state
    const state = history.state;
    if (state?.bookingId) {
      this.bookingId = state.bookingId;
      const totalAmount = state.totalAmount || 0;
      const serviceFee = Math.round(totalAmount * 0.05 * 100) / 100; // 5% platform fee

      this.rentalSummary = {
        itemName: state.itemTitle || 'Item',
        itemImage: state.itemImage || '/placeholder-item.svg',
        duration: `${state.totalDays || 1} ${state.totalDays === 1 ? 'day' : 'days'}`,
        rentalFee: totalAmount,
        serviceFee: serviceFee,
        securityDeposit: 0 // No deposit per business model
      };
    }

    this.loadWalletBalance();
  }

  loadWalletBalance() {
    const username = localStorage.getItem('username');
    if (username) {
      this.userService.getUserByUsername(username).subscribe({
        next: (user) => {
          if (user && user.walletBalance !== undefined) {
            this.walletBalance.set(user.walletBalance);
          }
        },
        error: (err) => console.error('Failed to load wallet balance', err)
      });
    }
  }

  selectPaymentMethod(method: PaymentMethodType) {
    this.selectedPaymentMethod.set(method);
    this.fawryReference.set(null);
    this.showPaymobIframe.set(false);
    this.errorMessage.set('');
    this.successMessage.set('');
  }

  handleSubmit() {
    const method = this.selectedPaymentMethod();

    if (method === 'WALLET' && !this.walletPhoneNumber()) {
      this.errorMessage.set('Please enter your Vodafone Cash phone number');
      return;
    }

    if (!this.bookingId) {
      this.errorMessage.set('No active booking selected for payment.');
      return;
    }

    this.isProcessing.set(true);
    this.errorMessage.set('');
    this.fawryReference.set(null);

    // Build payment request
    const request: InitiatePaymentRequest = {
      amount: this.totalAmount(),
      method: method,
      description: `Rental: ${this.rentalSummary.itemName} - ${this.rentalSummary.duration}`,
      bookingId: this.bookingId || undefined,
      phoneNumber: method === 'WALLET' ? this.walletPhoneNumber() : undefined
    };

    // Call the API
    this.paymentService.initiatePayment(request).subscribe({
      next: (response) => {
        this.isProcessing.set(false);
        this.handlePaymentResponse(response);
      },
      error: (err: any) => {
        this.isProcessing.set(false);
        this.errorMessage.set(err.error?.errorMessage || 'Payment failed. Please try again.');
        console.error('Payment error:', err);
      }
    });
  }

  private handlePaymentResponse(response: InitiatePaymentResponse) {
    if (!response.success) {
      this.errorMessage.set(response.errorMessage || 'Payment failed');
      return;
    }

    switch (response.method) {
      case 'CARD':
        // Open Paymob iframe
        if (response.paymentKey && response.iframeId) {
          const url = this.paymentService.getPaymobIframeUrl(response.iframeId, response.paymentKey);
          this.paymobIframeUrl.set(this.sanitizer.bypassSecurityTrustResourceUrl(url));
          this.showPaymobIframe.set(true);
          this.successMessage.set('Card payment form opened. Complete payment in the form below.');
        }
        break;

      case 'WALLET':
        // Redirect to wallet payment page
        if (response.redirectUrl) {
          this.successMessage.set('Redirecting to Vodafone Cash...');
          setTimeout(() => {
            window.location.href = response.redirectUrl!;
          }, 1000);
        }
        break;

      case 'FAWRY':
        // Show Fawry reference number
        if (response.fawryReference) {
          this.fawryReference.set(response.fawryReference);
          this.successMessage.set('Fawry payment initiated! Use the reference below at any Fawry store.');
        }
        break;

      case 'INTERNAL_WALLET':
        // Immediate success
        this.successMessage.set('Payment successful!');
        this.modalService.alert('Payment successful using your wallet balance!', 'Success');
        // Redirect to dashboard or bookings
        setTimeout(() => {
          this.router.navigate(['/dashboard']);
        }, 1500);
        break;
    }
  }

  copyFawryReference() {
    const ref = this.fawryReference();
    if (ref) {
      navigator.clipboard.writeText(ref);
      this.successMessage.set('Reference number copied to clipboard!');
    }
  }

  closeIframe() {
    this.showPaymobIframe.set(false);
    this.paymobIframeUrl.set(null);
  }
}