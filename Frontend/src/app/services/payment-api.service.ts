import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface Transaction {
    id: number;
    amount: number;
    type: 'PAYMENT' | 'PAYOUT' | 'REFUND' | 'DEPOSIT' | 'WITHDRAWAL';
    status: 'PENDING' | 'COMPLETED' | 'FAILED' | 'REFUNDED';
    description: string;
    createdAt: string;
    referenceNumber: string;
}

export interface InitiatePaymentRequest {
    amount: number;
    method: 'CARD' | 'WALLET' | 'FAWRY' | 'INTERNAL_WALLET';
    phoneNumber?: string;  // Required for WALLET payments
    bookingId?: number;
    description: string;
}

export interface InitiatePaymentResponse {
    success: boolean;
    errorMessage?: string;
    method: string;
    orderId: string;
    // For CARD payments
    paymentKey?: string;
    iframeId?: string;
    // For WALLET payments
    redirectUrl?: string;
    // For FAWRY payments
    fawryReference?: string;
}

@Injectable({ providedIn: 'root' })
export class PaymentApiService {
    private http = inject(HttpClient);
    private baseUrl = `${environment.apiUrl}/payments`;

    initiatePayment(request: InitiatePaymentRequest): Observable<InitiatePaymentResponse> {
        return this.http.post<InitiatePaymentResponse>(`${this.baseUrl}/initiate`, request);
    }

    getPaymobIframeUrl(iframeId: string, paymentKey: string): string {
        return `https://accept.paymob.com/api/acceptance/iframes/${iframeId}?payment_token=${paymentKey}`;
    }

    verifyPayment(params: Record<string, string>): Observable<{ verified: boolean }> {
        return this.http.get<{ verified: boolean }>(`${this.baseUrl}/verify`, { params });
    }

    getTransactionHistory(page: number = 0, size: number = 10): Observable<any> {
        return this.http.get<any>(`${this.baseUrl}/history`, {
            params: { page: page.toString(), size: size.toString() }
        });
    }
}
