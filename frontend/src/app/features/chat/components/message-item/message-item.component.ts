import { Component, Input, Output, EventEmitter, OnInit, SecurityContext } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatTooltipModule } from '@angular/material/tooltip';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { Message } from '../../../../core/models/chat.models';
import { marked } from 'marked';

@Component({
  selector: 'app-message-item',
  standalone: true,
  imports: [
    CommonModule,
    MatCardModule,
    MatIconModule,
    MatButtonModule,
    MatTooltipModule
  ],
  templateUrl: './message-item.component.html',
  styleUrl: './message-item.component.scss'
})
export class MessageItemComponent implements OnInit {
  @Input() message!: Message;
  @Output() copyCode = new EventEmitter<string>();

  renderedContent: SafeHtml = '';
  codeBlocks: string[] = [];

  constructor(private sanitizer: DomSanitizer) {
    // Configure marked
    marked.setOptions({
      gfm: true,
      breaks: true
    });
  }

  ngOnInit(): void {
    this.renderContent();
  }

  private renderContent(): void {
    if (this.message.role === 'user') {
      // For user messages, show the code block if present
      if (this.message.code) {
        this.codeBlocks = [this.message.code];
      }
      this.renderedContent = this.sanitizer.bypassSecurityTrustHtml(
        `<p>${this.escapeHtml(this.message.content)}</p>`
      );
    } else {
      // For assistant messages, parse markdown
      const html = marked.parse(this.message.content) as string;
      this.renderedContent = this.sanitizer.bypassSecurityTrustHtml(html);
      this.extractCodeBlocks(this.message.content);
    }
  }

  private escapeHtml(text: string): string {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
  }

  private extractCodeBlocks(content: string): void {
    const codeBlockRegex = /```[\w]*\n([\s\S]*?)```/g;
    let match;
    this.codeBlocks = [];
    while ((match = codeBlockRegex.exec(content)) !== null) {
      this.codeBlocks.push(match[1].trim());
    }
  }

  onCopyCode(code: string): void {
    this.copyCode.emit(code);
  }

  get isUser(): boolean {
    return this.message.role === 'user';
  }

  get timestamp(): string {
    return this.message.timestamp.toLocaleTimeString([], {
      hour: '2-digit',
      minute: '2-digit'
    });
  }
}
