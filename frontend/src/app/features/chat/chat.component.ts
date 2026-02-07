import { Component, ViewChild, ElementRef, AfterViewChecked, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatMenuModule } from '@angular/material/menu';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';

import { ChatService } from '../../core/services/chat.service';
import { ChatAction, Message } from '../../core/models/chat.models';
import { MessageItemComponent } from './components/message-item/message-item.component';

@Component({
  selector: 'app-chat',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatToolbarModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatProgressSpinnerModule,
    MatTooltipModule,
    MatMenuModule,
    MatSnackBarModule,
    MatSlideToggleModule,
    MessageItemComponent
  ],
  templateUrl: './chat.component.html',
  styleUrl: './chat.component.scss'
})
export class ChatComponent implements AfterViewChecked {
  @ViewChild('messageContainer') private messageContainer!: ElementRef;
  @ViewChild('codeInput') private codeInput!: ElementRef;

  codeContent = signal<string>('');
  selectedLanguage = signal<string>('auto');
  errorMessage = signal<string>('');
  showErrorInput = signal<boolean>(false);

  languages = [
    { value: 'auto', label: 'Auto-detect' },
    { value: 'javascript', label: 'JavaScript' },
    { value: 'typescript', label: 'TypeScript' },
    { value: 'python', label: 'Python' },
    { value: 'java', label: 'Java' },
    { value: 'cpp', label: 'C++' },
    { value: 'csharp', label: 'C#' },
    { value: 'go', label: 'Go' },
    { value: 'rust', label: 'Rust' },
    { value: 'php', label: 'PHP' },
    { value: 'ruby', label: 'Ruby' },
    { value: 'swift', label: 'Swift' },
    { value: 'kotlin', label: 'Kotlin' }
  ];

  actions = [
    { action: ChatAction.EXPLAIN, icon: 'school', label: 'Explain', tooltip: 'Explain this code' },
    { action: ChatAction.GENERATE, icon: 'code', label: 'Examples', tooltip: 'Generate examples' },
    { action: ChatAction.REVIEW, icon: 'rate_review', label: 'Review', tooltip: 'Code review' }
  ];

  advancedActions = [
    { action: ChatAction.OPTIMIZE, icon: 'speed', label: 'Optimize', tooltip: 'Optimize code' },
    { action: ChatAction.COMPLEXITY, icon: 'analytics', label: 'Complexity', tooltip: 'Analyze complexity' },
    { action: ChatAction.ERROR_EXPLAIN, icon: 'bug_report', label: 'Explain Error', tooltip: 'Explain error' }
  ];

  messages = computed(() => this.chatService.messages());
  isLoading = computed(() => this.chatService.isLoading());
  activeProvider = computed(() => this.chatService.activeProvider());
  useStreaming = computed(() => this.chatService.useStreaming());

  private shouldScroll = false;

  constructor(
    public chatService: ChatService,
    private snackBar: MatSnackBar
  ) {}

  ngAfterViewChecked(): void {
    if (this.shouldScroll) {
      this.scrollToBottom();
      this.shouldScroll = false;
    }
  }

  async onAction(action: ChatAction): Promise<void> {
    const code = this.codeContent().trim();
    if (!code) {
      this.snackBar.open('Please enter some code first', 'Close', { duration: 3000 });
      return;
    }

    const language = this.selectedLanguage() === 'auto' ? undefined : this.selectedLanguage();
    const error = action === ChatAction.ERROR_EXPLAIN ? this.errorMessage() : undefined;

    this.shouldScroll = true;
    await this.chatService.processAction(code, action, language, error);
    this.shouldScroll = true;
  }

  toggleErrorInput(): void {
    this.showErrorInput.update(v => !v);
  }

  clearChat(): void {
    this.chatService.clearMessages();
    this.codeContent.set('');
    this.errorMessage.set('');
    this.showErrorInput.set(false);
  }

  switchProvider(provider: string): void {
    this.chatService.switchProvider(provider).subscribe({
      next: (res) => {
        if (res.status === 'success') {
          this.chatService.activeProvider.set(provider);
          this.snackBar.open(`Switched to ${provider}`, 'Close', { duration: 2000 });
        } else {
          this.snackBar.open(res.message || 'Failed to switch provider', 'Close', { duration: 3000 });
        }
      },
      error: (err) => {
        this.snackBar.open('Failed to switch provider', 'Close', { duration: 3000 });
      }
    });
  }

  copyCode(code: string): void {
    navigator.clipboard.writeText(code).then(() => {
      this.snackBar.open('Code copied to clipboard', 'Close', { duration: 2000 });
    });
  }

  private scrollToBottom(): void {
    try {
      this.messageContainer.nativeElement.scrollTop = this.messageContainer.nativeElement.scrollHeight;
    } catch (err) {}
  }

  onCodePaste(event: ClipboardEvent): void {
    // Allow paste - no special handling needed
  }

  handleKeydown(event: KeyboardEvent): void {
    // Ctrl+Enter to explain code
    if (event.ctrlKey && event.key === 'Enter') {
      event.preventDefault();
      this.onAction(ChatAction.EXPLAIN);
    }
  }

  trackByMessageId(index: number, message: Message): string {
    return message.id;
  }

  toggleStreaming(): void {
    this.chatService.toggleStreaming();
    const mode = this.useStreaming() ? 'enabled' : 'disabled';
    this.snackBar.open(`Streaming ${mode}`, 'Close', { duration: 2000 });
  }
}
