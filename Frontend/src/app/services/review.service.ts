import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ReviewService {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiUrl}/reviews`;

  addUserReview(targetUserId: number, rating: number): Observable<any> {
    const params = new HttpParams()
      .set('rating', rating.toString());

    return this.http.post(`${this.baseUrl}/user/${targetUserId}`, null, { params });
  }
}
