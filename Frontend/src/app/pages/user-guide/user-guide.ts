import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import {
  LucideAngularModule,
  Compass,
  Package,
  Handshake,
  ArrowLeft,
  Check,
  LucideIconData,
} from 'lucide-angular';
import { NavbarLoggedInComponent } from '../../components/navbar-logged-in/navbar-logged-in.component';

interface GuideSection {
  title: string;
  description: string;
  bullets: string[];
  icon: LucideIconData;
}

interface GuideStep {
  title: string;
  detail: string;
}

@Component({
  selector: 'app-user-guide',
  standalone: true,
  imports: [CommonModule, LucideAngularModule, RouterLink, NavbarLoggedInComponent],
  templateUrl: './user-guide.html',
  styleUrl: './user-guide.css'
})
export class UserGuide {
  readonly ArrowLeftIcon = ArrowLeft;
  readonly CheckIcon = Check;

  readonly overviewSections: GuideSection[] = [
    {
      title: 'Browse or request nearby items',
      description: 'Search approved listings around your area or post an item request when you cannot find what you need.',
      bullets: [
        'Filter listings by keyword, category, EGP rate, and map radius',
        'Check item condition, owner rating, and daily or hourly rates before booking',
        'Post a request on the Requests page so neighbors can offer matching gear'
      ],
      icon: Compass
    },
    {
      title: 'List an item you own',
      description: 'Turn unused tools, cameras, or household equipment into rental listings in three steps.',
      bullets: [
        'Add title, category, condition, daily or hourly rate in EGP, and up to 6 photos',
        'Pin the pickup location on the interactive map',
        'New and edited listings are reviewed by admins before appearing in search'
      ],
      icon: Package
    },
    {
      title: 'Book, pay, and track returns',
      description: 'Manage incoming booking requests, payments, and active handoffs from your Dashboard.',
      bullets: [
        'Pay booking totals via Agarly wallet balance, Paymob Card, or mobile wallet',
        'Track borrowed items, lent items, and wallet payouts in one place',
        'Mark lent items returned once the borrower hands the item back'
      ],
      icon: Handshake
    }
  ];

  readonly safetySteps: GuideStep[] = [
    {
      title: 'Verify your email address',
      detail: 'Complete the 6-digit OTP verification on your profile so neighbors know your account is verified.'
    },
    {
      title: 'Review rental dates and pickup location',
      detail: 'Confirm exact pickup hours, condition notes, and return dates before accepting or starting a rental.'
    },
    {
      title: 'Confirm returns in Dashboard',
      detail: 'Both lender and borrower can confirm return completion in Dashboard once the item comes back.'
    }
  ];
}
