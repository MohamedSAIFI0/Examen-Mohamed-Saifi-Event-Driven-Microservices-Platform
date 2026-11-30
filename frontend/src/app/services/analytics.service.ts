import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';
import { OrderAnalyticsWindow } from '../models/analytics.model';

@Injectable({
  providedIn: 'root'
})
export class AnalyticsService {
  constructor(private api: ApiService) {}

  getLatestAnalytics(): Observable<OrderAnalyticsWindow> {
    return this.api.get<OrderAnalyticsWindow>('/api/analytics/latest');
  }

  getAnalyticsHistory(): Observable<OrderAnalyticsWindow[]> {
    return this.api.get<OrderAnalyticsWindow[]>('/api/analytics/history');
  }

  connectLiveStream(): Observable<OrderAnalyticsWindow> {
    return new Observable<OrderAnalyticsWindow>(observer => {
      const eventSource = new EventSource(this.api.getLiveStreamUrl('/api/analytics/live'));

      eventSource.addEventListener('analytics', (event: MessageEvent) => {
        try {
          const data: OrderAnalyticsWindow = JSON.parse(event.data);
          observer.next(data);
        } catch (e) {
          console.error('Error parsing SSE analytics data', e);
        }
      });

      eventSource.addEventListener('init', (event: MessageEvent) => {
        try {
          const data: OrderAnalyticsWindow = JSON.parse(event.data);
          observer.next(data);
        } catch (e) {
          console.error('Error parsing SSE init data', e);
        }
      });

      eventSource.onerror = error => {
        console.warn('SSE stream connection warning/reconnect', error);
      };

      return () => {
        eventSource.close();
      };
    });
  }
}
