import { Injectable, NgZone } from '@angular/core';
import { Observable, Subject } from 'rxjs';
import { ChatAction, ChatRequest } from '../models/chat.models';
import { environment } from '../../../environments/environment';

export interface StreamEvent {
  type: 'data' | 'error' | 'complete';
  content?: string;
  error?: string;
}

@Injectable({
  providedIn: 'root'
})
export class StreamingService {
  private apiUrl = environment.apiUrl;

  constructor(private zone: NgZone) {}

  /**
   * Stream chat response using Server-Sent Events (SSE)
   * Uses POST with fetch API since EventSource only supports GET
   */
  streamChat(request: ChatRequest): Observable<StreamEvent> {
    const subject = new Subject<StreamEvent>();

    this.streamWithFetch(request, subject);

    return subject.asObservable();
  }

  private async streamWithFetch(request: ChatRequest, subject: Subject<StreamEvent>): Promise<void> {
    try {
      const response = await fetch(`${this.apiUrl}/chat/stream`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Accept': 'text/event-stream'
        },
        body: JSON.stringify(request)
      });

      if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`);
      }

      const reader = response.body?.getReader();
      if (!reader) {
        throw new Error('No response body');
      }

      const decoder = new TextDecoder();
      let buffer = '';

      while (true) {
        const { done, value } = await reader.read();

        if (done) {
          this.zone.run(() => {
            subject.next({ type: 'complete' });
            subject.complete();
          });
          break;
        }

        buffer += decoder.decode(value, { stream: true });

        // Process complete lines
        const lines = buffer.split('\n');
        buffer = lines.pop() || ''; // Keep incomplete line in buffer

        for (const line of lines) {
          if (line.startsWith('data:')) {
            const data = line.slice(5).trim();
            if (data && data !== '[DONE]') {
              this.zone.run(() => {
                subject.next({ type: 'data', content: data });
              });
            }
          }
        }
      }
    } catch (error: any) {
      this.zone.run(() => {
        subject.next({ type: 'error', error: error.message });
        subject.complete();
      });
    }
  }

  /**
   * Stream using EventSource (GET only) - fallback method
   */
  streamWithEventSource(
    code: string,
    action: ChatAction,
    language?: string,
    sessionId?: string
  ): Observable<StreamEvent> {
    const subject = new Subject<StreamEvent>();

    const params = new URLSearchParams({
      code,
      action,
      ...(language && { language }),
      ...(sessionId && { sessionId })
    });

    const eventSource = new EventSource(`${this.apiUrl}/chat/stream?${params.toString()}`);

    eventSource.onmessage = (event) => {
      this.zone.run(() => {
        if (event.data === '[DONE]') {
          subject.next({ type: 'complete' });
          eventSource.close();
          subject.complete();
        } else {
          subject.next({ type: 'data', content: event.data });
        }
      });
    };

    eventSource.onerror = (error) => {
      this.zone.run(() => {
        subject.next({ type: 'error', error: 'Stream connection error' });
        eventSource.close();
        subject.complete();
      });
    };

    return subject.asObservable();
  }
}
