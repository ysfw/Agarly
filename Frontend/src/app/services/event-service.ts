import { inject, Injectable, NgZone } from '@angular/core';
import { Observable, Observer, retry, Subject, Subscription, takeUntil, timer } from 'rxjs';
import { map } from 'rxjs/operators';
import { AuthService } from './auth.service';
import { sseEvent } from '../models/sse-event.model';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root',
})
export class EventService {
  private readonly streamUrl: string = `${environment.apiUrl}/event-stream`;
  private readonly reconnectionDelay: number = 5000;
  private stopStream$ = new Subject<void>();
  private eventsSubject = new Subject<sseEvent>();
  private sseInitialized = false;
  private sseSubscription?: Subscription;
  private worker: Worker | null = null;

  private ngZone = inject(NgZone);
  private authService = inject(AuthService);

  constructor() {
    this.authService.loginSuccess$.subscribe(() => {
      this.initializeSSE();
    });

    if (this.getActiveToken()) {
      this.initializeSSE();
    }

    this.authService.logout$.subscribe(() => {
      this.stopEvents();
    });
  }

  public getEvents(): Observable<sseEvent> {
    return this.eventsSubject.asObservable();
  }

  private getActiveToken(): string | null {
    const isAdminRoute = typeof window !== 'undefined' && window.location.pathname.startsWith('/admin');
    return isAdminRoute
      ? (localStorage.getItem('adminToken') || this.authService.getToken())
      : (this.authService.getToken() || localStorage.getItem('adminToken'));
  }

  public initializeSSE(): void {
    const token = this.getActiveToken();
    if (this.sseInitialized || !token) {
      return;
    }
    this.sseInitialized = true;

    this.sseSubscription = this.createEventObservable().pipe(
      map((rawStringData: string) => {
        const cleanJSON = rawStringData.trim().replace(/^data:/, '').trim();
        return JSON.parse(cleanJSON) as sseEvent;
      }),
      takeUntil(this.stopStream$),
      retry({
        delay: (error) => {
          console.warn('SSE connection failed. Retrying in 5s.', error);
          return timer(this.reconnectionDelay);
        }
      })
    ).subscribe({
      next: (event) => this.eventsSubject.next(event),
      error: (err) => console.error('SSE Error in EventService:', err)
    });
  }

  private createEventObservable(): Observable<string> {
    return new Observable<string>((observer: Observer<string>) => {
      if (typeof Worker === 'undefined') {
        observer.error(new Error('Web Workers not supported'));
        return;
      }

      const worker = new Worker(new URL('../workers/sse.worker', import.meta.url));
      this.worker = worker;

      worker.onmessage = ({ data }) => {
        if (data.type === 'EVENT') {
          this.ngZone.run(() => observer.next(data.payload));
        } else if (data.type === 'ERROR') {
          if (data.error.status === 401) {
            console.warn('SSE Unauthorized (401). Stopping stream.');
            this.ngZone.run(() => {
              if (this.authService.getToken()) {
                this.authService.logout();
              } else {
                this.stopEvents();
              }
            });
          } else {
            console.error('SSE Worker Error:', data.error);
            this.ngZone.run(() => observer.error(data.error));
          }
        }
      };

      worker.postMessage({
        type: 'CONNECT',
        payload: {
          url: this.streamUrl,
          token: this.getActiveToken()
        }
      });

      return () => {
        worker.postMessage({ type: 'STOP' });
        worker.terminate();
        if (this.worker === worker) {
          this.worker = null;
        }
      };
    });
  }

  public stopEvents(): void {
    this.stopStream$.next();
    this.sseSubscription?.unsubscribe();
    this.sseSubscription = undefined;
    this.sseInitialized = false;
    if (this.worker) {
      this.worker.postMessage({ type: 'STOP' });
      this.worker.terminate();
      this.worker = null;
    }
  }
}
