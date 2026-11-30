import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { KeycloakService } from 'keycloak-angular';
import { Observable, from, switchMap } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  private readonly gatewayUrl = 'http://localhost:8888';

  constructor(
    private http: HttpClient,
    private keycloak: KeycloakService
  ) {}

  private getHeaders(): Observable<HttpHeaders> {
    return from(this.keycloak.getToken()).pipe(
      switchMap(token => {
        const headers = new HttpHeaders({
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        });
        return from(Promise.resolve(headers));
      })
    );
  }

  get<T>(path: string): Observable<T> {
    return this.getHeaders().pipe(
      switchMap(headers => this.http.get<T>(`${this.gatewayUrl}${path}`, { headers }))
    );
  }

  post<T>(path: string, body: any): Observable<T> {
    return this.getHeaders().pipe(
      switchMap(headers => this.http.post<T>(`${this.gatewayUrl}${path}`, body, { headers }))
    );
  }

  put<T>(path: string, body: any = {}): Observable<T> {
    return this.getHeaders().pipe(
      switchMap(headers => this.http.put<T>(`${this.gatewayUrl}${path}`, body, { headers }))
    );
  }

  delete<T>(path: string): Observable<T> {
    return this.getHeaders().pipe(
      switchMap(headers => this.http.delete<T>(`${this.gatewayUrl}${path}`, { headers }))
    );
  }

  getLiveStreamUrl(path: string): string {
    return `${this.gatewayUrl}${path}`;
  }
}
