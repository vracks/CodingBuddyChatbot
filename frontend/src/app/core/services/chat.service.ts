import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, Subject, firstValueFrom } from 'rxjs';
import { ChatAction, ChatRequest, ChatResponse, Message, ProviderInfo } from '../models/chat.models';
import { StreamingService } from './streaming.service';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ChatService {
  private apiUrl = environment.apiUrl;
  private http = inject(HttpClient);
  private streamingService = inject(StreamingService);

  // Signal-based state management
  messages = signal<Message[]>([]);
  isLoading = signal<boolean>(false);
  currentSessionId = signal<string | null>(null);
  activeProvider = signal<string>('openai');
  useStreaming = signal<boolean>(false); // Can enable streaming mode

  constructor() {
    this.generateSessionId();
    this.loadProvider();
  }

  private generateSessionId(): void {
    this.currentSessionId.set(crypto.randomUUID());
  }

  private loadProvider(): void {
    this.getProvider().subscribe({
      next: (info) => this.activeProvider.set(info.active),
      error: () => console.warn('Could not load provider info')
    });
  }

  // Core API methods
  explainCode(code: string, language?: string): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(`${this.apiUrl}/chat/explain`, { code, language });
  }

  generateExamples(code: string, language?: string): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(`${this.apiUrl}/chat/generate`, { code, language });
  }

  reviewCode(code: string, language?: string): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(`${this.apiUrl}/chat/review`, { code, language });
  }

  optimizeCode(code: string, language?: string): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(`${this.apiUrl}/chat/optimize`, { code, language });
  }

  analyzeComplexity(code: string, language?: string): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(`${this.apiUrl}/chat/complexity`, { code, language });
  }

  explainError(code: string, errorMessage: string, language?: string): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(`${this.apiUrl}/chat/explain-error`, {
      code,
      language,
      errorMessage
    });
  }

  sendMessage(request: ChatRequest): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(`${this.apiUrl}/chat/message`, {
      ...request,
      sessionId: this.currentSessionId()
    });
  }

  // Provider management
  getProvider(): Observable<ProviderInfo> {
    return this.http.get<ProviderInfo>(`${this.apiUrl}/chat/provider`);
  }

  switchProvider(provider: string): Observable<{ status: string; provider?: string; message?: string }> {
    return this.http.post<{ status: string; provider?: string; message?: string }>(
      `${this.apiUrl}/chat/provider`,
      { provider }
    );
  }

  // Message management
  addUserMessage(content: string, code?: string, language?: string, action?: ChatAction): Message {
    const message: Message = {
      id: crypto.randomUUID(),
      role: 'user',
      content,
      code,
      language,
      action,
      timestamp: new Date()
    };
    this.messages.update(msgs => [...msgs, message]);
    return message;
  }

  addAssistantMessage(content: string, isStreaming = false): Message {
    const message: Message = {
      id: crypto.randomUUID(),
      role: 'assistant',
      content,
      timestamp: new Date(),
      isStreaming
    };
    this.messages.update(msgs => [...msgs, message]);
    return message;
  }

  updateLastAssistantMessage(content: string, isStreaming = true): void {
    this.messages.update(msgs => {
      const updated = [...msgs];
      for (let i = updated.length - 1; i >= 0; i--) {
        if (updated[i].role === 'assistant') {
          updated[i] = { ...updated[i], content, isStreaming };
          break;
        }
      }
      return updated;
    });
  }

  finishStreaming(): void {
    this.messages.update(msgs => {
      const updated = [...msgs];
      for (let i = updated.length - 1; i >= 0; i--) {
        if (updated[i].role === 'assistant' && updated[i].isStreaming) {
          updated[i] = { ...updated[i], isStreaming: false };
          break;
        }
      }
      return updated;
    });
  }

  clearMessages(): void {
    this.messages.set([]);
    this.generateSessionId();
  }

  // Streaming
  streamChat(request: ChatRequest): Observable<string> {
    const subject = new Subject<string>();

    const eventSource = new EventSource(
      `${this.apiUrl}/chat/stream?${new URLSearchParams({
        code: request.code,
        action: request.action,
        language: request.language || '',
        sessionId: this.currentSessionId() || ''
      }).toString()}`
    );

    eventSource.onmessage = (event) => {
      subject.next(event.data);
    };

    eventSource.onerror = () => {
      eventSource.close();
      subject.complete();
    };

    return subject.asObservable();
  }

  // Process action with loading state
  async processAction(
    code: string,
    action: ChatAction,
    language?: string,
    errorMessage?: string
  ): Promise<void> {
    this.isLoading.set(true);

    // Add user message
    const actionLabels: Record<ChatAction, string> = {
      [ChatAction.EXPLAIN]: 'Explain this code',
      [ChatAction.GENERATE]: 'Generate examples for this',
      [ChatAction.REVIEW]: 'Review this code',
      [ChatAction.OPTIMIZE]: 'Optimize this code',
      [ChatAction.COMPLEXITY]: 'Analyze complexity',
      [ChatAction.ERROR_EXPLAIN]: 'Explain this error',
      [ChatAction.GENERAL]: 'Help with this'
    };

    this.addUserMessage(actionLabels[action], code, language, action);

    // Use streaming or regular response based on setting
    if (this.useStreaming()) {
      this.processActionWithStreaming(code, action, language, errorMessage);
    } else {
      await this.processActionRegular(code, action, language, errorMessage);
    }
  }

  private async processActionRegular(
    code: string,
    action: ChatAction,
    language?: string,
    errorMessage?: string
  ): Promise<void> {
    try {
      let response: ChatResponse;

      switch (action) {
        case ChatAction.EXPLAIN:
          response = await firstValueFrom(this.explainCode(code, language));
          break;
        case ChatAction.GENERATE:
          response = await firstValueFrom(this.generateExamples(code, language));
          break;
        case ChatAction.REVIEW:
          response = await firstValueFrom(this.reviewCode(code, language));
          break;
        case ChatAction.OPTIMIZE:
          response = await firstValueFrom(this.optimizeCode(code, language));
          break;
        case ChatAction.COMPLEXITY:
          response = await firstValueFrom(this.analyzeComplexity(code, language));
          break;
        case ChatAction.ERROR_EXPLAIN:
          response = await firstValueFrom(this.explainError(code, errorMessage || '', language));
          break;
        default:
          response = await firstValueFrom(this.sendMessage({ code, action, language }));
      }

      if (response.success) {
        this.addAssistantMessage(response.response);
      } else {
        this.addAssistantMessage(`Error: ${response.errorMessage}`);
      }
    } catch (error: any) {
      this.addAssistantMessage(`Error: ${error.message || 'Failed to get response'}`);
    } finally {
      this.isLoading.set(false);
    }
  }

  private processActionWithStreaming(
    code: string,
    action: ChatAction,
    language?: string,
    errorMessage?: string
  ): void {
    const request: ChatRequest = {
      code,
      action,
      language,
      errorMessage,
      sessionId: this.currentSessionId() || undefined
    };

    // Add empty assistant message for streaming
    this.addAssistantMessage('', true);
    let accumulatedContent = '';

    this.streamingService.streamChat(request).subscribe({
      next: (event) => {
        if (event.type === 'data' && event.content) {
          accumulatedContent += event.content;
          this.updateLastAssistantMessage(accumulatedContent, true);
        } else if (event.type === 'error') {
          this.updateLastAssistantMessage(`Error: ${event.error}`, false);
          this.isLoading.set(false);
        } else if (event.type === 'complete') {
          this.finishStreaming();
          this.isLoading.set(false);
        }
      },
      error: (err) => {
        this.updateLastAssistantMessage(`Error: ${err.message || 'Stream failed'}`, false);
        this.isLoading.set(false);
      },
      complete: () => {
        this.finishStreaming();
        this.isLoading.set(false);
      }
    });
  }

  toggleStreaming(): void {
    this.useStreaming.update(v => !v);
  }
}
