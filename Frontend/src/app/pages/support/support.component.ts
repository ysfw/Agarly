import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { FormsModule, NgForm } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { LucideAngularModule, ArrowLeft, BookOpen, Ticket, ChevronDown, Send } from 'lucide-angular';
import { SupportService } from '../../services/support.service';
import { NavbarLoggedInComponent } from '../../components/navbar-logged-in/navbar-logged-in.component';

@Component({
  selector: 'app-support',
  standalone: true,
  imports: [CommonModule, FormsModule, LucideAngularModule, NavbarLoggedInComponent],
  templateUrl: './support.component.html',
  styleUrl: './support.component.css'
})
export class SupportComponent {
  readonly ArrowLeftIcon = ArrowLeft;
  readonly BookOpenIcon = BookOpen;
  readonly TicketIcon = Ticket;
  readonly ChevronDownIcon = ChevronDown;
  readonly SendIcon = Send;

  subject = '';
  message = '';
  isSubmitting = false;
  successMessage = '';
  errorMessage = '';

  private router = inject(Router);
  private supportService = inject(SupportService);

  goBack() {
    this.router.navigate(['/settings']);
  }

  openUserGuide() {
    this.router.navigate(['/user-guide']);
  }

  handleSubmit(form: NgForm) {
    if (form.invalid || this.isSubmitting) {
      return;
    }

    this.isSubmitting = true;
    this.successMessage = '';
    this.errorMessage = '';

    const subject = this.subject.trim();
    const message = this.message.trim();

    this.supportService.createTicket(subject, message).subscribe({
      next: (ticket) => {
        this.successMessage = `Support request sent!`;
        this.isSubmitting = false;
        form.resetForm();
      },
      error: () => {
        this.errorMessage = 'Something went wrong while sending your request. Please try again later.';
        this.isSubmitting = false;
      }
    });
  }

  viewTickets() {
    this.router.navigate(['/tickets']);
  }
}