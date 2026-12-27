import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { LucideAngularModule, ArrowLeft, X, Ticket } from 'lucide-angular';
import { SupportService, SupportTicket } from '../../services/support.service';
import { NavbarLoggedInComponent } from '../../components/navbar-logged-in/navbar-logged-in.component';

@Component({
  selector: 'app-tickets',
  standalone: true,
  imports: [CommonModule, LucideAngularModule, NavbarLoggedInComponent],
  templateUrl: './tickets.html',
  styleUrl: './tickets.css',
})
export class TicketsComponent implements OnInit {
  readonly ArrowLeftIcon = ArrowLeft;
  readonly XIcon = X;
  readonly TicketIcon = Ticket;

  private supportService = inject(SupportService);
  private router = inject(Router);

  tickets = signal<SupportTicket[]>([]);
  isLoading = signal(true);
  error = signal('');
  selectedTicket = signal<SupportTicket | null>(null);

  ngOnInit(): void {
    this.fetchTickets();
  }

  fetchTickets(): void {
    this.isLoading.set(true);
    this.error.set('');

    this.supportService.getTickets().subscribe({
      next: (data) => {
        this.tickets.set(data);
        this.isLoading.set(false);
      },
      error: () => {
        this.error.set('Unable to load tickets right now. Please try again.');
        this.isLoading.set(false);
      }
    });
  }

  statusClass(status: string): string {
    switch (status?.toUpperCase()) {
      case 'PENDING':
        return 'bg-amber-50 text-amber-800 border border-amber-200';
      case 'OPEN':
        return 'bg-brand-50 text-brand-700 border border-brand-200';
      case 'CLOSED':
        return 'bg-emerald-50 text-emerald-800 border border-emerald-200';
      default:
        return 'bg-slate-100 text-slate-700 border border-slate-200';
    }
  }

  viewTicket(ticket: SupportTicket): void {
    this.selectedTicket.set(ticket);
  }

  goBack(): void {
    this.router.navigate(['/support']);
  }
}
