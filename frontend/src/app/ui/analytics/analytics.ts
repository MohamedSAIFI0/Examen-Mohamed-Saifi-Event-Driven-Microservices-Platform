import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Subscription } from 'rxjs';
import { AnalyticsService } from '../../services/analytics.service';
import { OrderAnalyticsWindow } from '../../models/analytics.model';

@Component({
  selector: 'app-analytics',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './analytics.html',
  styleUrls: ['./analytics.css']
})
export class Analytics implements OnInit, OnDestroy {
  latestWindow?: OrderAnalyticsWindow;
  history: OrderAnalyticsWindow[] = [];
  isConnected: boolean = false;
  windowCountdown: number = 5;

  private sseSub?: Subscription;
  private timerInterval?: any;

  constructor(private analyticsService: AnalyticsService) {}

  ngOnInit(): void {
    this.loadHistory();
    this.startLiveStream();
    this.startCountdown();
  }

  ngOnDestroy(): void {
    if (this.sseSub) {
      this.sseSub.unsubscribe();
    }
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
    }
  }

  loadHistory(): void {
    this.analyticsService.getAnalyticsHistory().subscribe({
      next: (data) => (this.history = data),
      error: (e) => console.warn('Could not load analytics history', e)
    });
  }

  startLiveStream(): void {
    this.sseSub = this.analyticsService.connectLiveStream().subscribe({
      next: (windowData) => {
        this.isConnected = true;
        this.latestWindow = windowData;
        this.windowCountdown = 5; // reset countdown upon new window event

        // Add to history if unique
        const exists = this.history.some(h => h.windowStart === windowData.windowStart);
        if (!exists) {
          this.history.unshift(windowData);
          if (this.history.length > 30) {
            this.history.pop();
          }
        }
      },
      error: (e) => {
        console.error('SSE connection error', e);
        this.isConnected = false;
      }
    });
  }

  startCountdown(): void {
    this.timerInterval = setInterval(() => {
      if (this.windowCountdown > 0) {
        this.windowCountdown--;
      } else {
        this.windowCountdown = 5;
      }
    }, 1000);
  }

  // Calculate dynamic bar height for SVG Chart (0 to 100%)
  getBarHeight(amount: number): number {
    const maxAmount = Math.max(...this.history.map(h => h.totalAmount), 100);
    return Math.max(10, Math.min(100, Math.round((amount / maxAmount) * 100)));
  }
}
