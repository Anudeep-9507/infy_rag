import { Component, inject, ViewChild, ElementRef, AfterViewChecked } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ChatService } from '../../core/services/chat.service';
import { RoleService } from '../../core/services/role.service';
import { Citation } from '../../core/models/chat.model';
import { marked } from 'marked';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';

interface ChatMessage {
  role: 'user' | 'assistant';
  content: string;
  citations?: Citation[];
  safeHtml?: SafeHtml;
}

@Component({
  selector: 'app-chat',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="chat-container">
      <div class="chat-header">
        <h2>Passport AI Assistant</h2>
        <div class="toggle-container">
          <button (click)="newChat()" class="btn-new-chat" *ngIf="messages.length > 0">New Chat</button>
          <label class="toggle-switch">
            <input type="checkbox" [(ngModel)]="isStreamMode">
            <span class="slider"></span>
          </label>
          <span class="mode-label">{{ isStreamMode ? 'Stream Mode' : 'Sync Mode' }}</span>
        </div>
      </div>

      <div class="chat-messages" #scrollMe>
        <div *ngIf="messages.length === 0" class="empty-state">
          <div class="empty-icon">🤖</div>
          <h3>How can I help you today?</h3>
          <p>Ask me questions about passport requirements, police verification, or the CCTNS workflow.</p>
        </div>

        <div *ngFor="let msg of messages" class="message-wrapper" [ngClass]="msg.role">
          <div class="avatar">{{ msg.role === 'user' ? roleService.currentRole().charAt(0) : 'AI' }}</div>
          <div class="message-content">
            <div class="text-content" [innerHTML]="msg.safeHtml || msg.content"></div>
            <div class="citations-container" *ngIf="msg.citations && msg.citations.length > 0">
              <h4>Sources:</h4>
              <div class="citation-cards">
                <div class="citation-card" *ngFor="let citation of msg.citations">
                  <div class="citation-header">
                    <span class="file-name">{{ citation.documentCode }} v{{ citation.version }}</span>
                    <span class="page-number" *ngIf="citation.page">Page {{ citation.page }}</span>
                  </div>
                  <div class="citation-body">
                    <strong>{{ citation.title }}</strong>
                    <br/>
                    <small>Type: {{ citation.docType }} | Effective: {{ citation.effectiveDate }}</small>
                    <span *ngIf="citation.section"> | Section: {{ citation.section }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
        <div *ngIf="isLoading" class="loading-indicator">
          <span class="dot"></span><span class="dot"></span><span class="dot"></span>
        </div>
      </div>

      <div class="chat-input-container">
        <textarea 
          [(ngModel)]="currentInput" 
          (keydown.enter)="onEnter($event)"
          placeholder="Type your question here... (Press Enter to send)"
          rows="3"
        ></textarea>
        <button (click)="sendMessage()" [disabled]="!currentInput.trim() || isLoading" class="send-btn">
          Send
        </button>
      </div>
    </div>
  `,
  styles: [`
    .chat-container { display: flex; flex-direction: column; height: 100%; max-width: 900px; margin: 0 auto; background: white; border-radius: 0.75rem; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1); overflow: hidden; }
    .chat-header { display: flex; justify-content: space-between; align-items: center; padding: 1.5rem; border-bottom: 1px solid #e2e8f0; background: #f8fafc; }
    .chat-header h2 { margin: 0; color: #1e293b; font-size: 1.25rem; font-family: 'Inter', sans-serif; }
    .toggle-container { display: flex; align-items: center; gap: 0.75rem; }
    .btn-new-chat { padding: 0.4rem 0.8rem; background: #e2e8f0; color: #475569; border: none; border-radius: 0.25rem; font-size: 0.85rem; font-weight: 600; cursor: pointer; transition: background 0.2s; }
    .btn-new-chat:hover { background: #cbd5e1; }
    .toggle-switch { position: relative; display: inline-block; width: 44px; height: 24px; }
    .toggle-switch input { opacity: 0; width: 0; height: 0; }
    .slider { position: absolute; cursor: pointer; top: 0; left: 0; right: 0; bottom: 0; background-color: #cbd5e1; transition: .4s; border-radius: 24px; }
    .slider:before { position: absolute; content: ""; height: 18px; width: 18px; left: 3px; bottom: 3px; background-color: white; transition: .4s; border-radius: 50%; }
    input:checked + .slider { background-color: #2563eb; }
    input:checked + .slider:before { transform: translateX(20px); }
    .mode-label { font-size: 0.875rem; color: #64748b; font-weight: 500; }
    .chat-messages { flex: 1; padding: 1.5rem; overflow-y: auto; display: flex; flex-direction: column; gap: 1.5rem; background: #fafafa; }
    .empty-state { text-align: center; margin: auto; color: #64748b; padding: 3rem 1rem; }
    .empty-icon { font-size: 3rem; margin-bottom: 1rem; }
    .empty-state h3 { color: #334155; margin-bottom: 0.5rem; }
    .message-wrapper { display: flex; gap: 1rem; max-width: 85%; }
    .message-wrapper.user { align-self: flex-end; flex-direction: row-reverse; }
    .message-wrapper.assistant { align-self: flex-start; }
    .avatar { width: 36px; height: 36px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-weight: 600; flex-shrink: 0; }
    .user .avatar { background: #2563eb; color: white; }
    .assistant .avatar { background: #10b981; color: white; }
    .message-content { padding: 1rem 1.25rem; border-radius: 1rem; position: relative; line-height: 1.5; font-size: 0.95rem; word-break: break-word; }
    .user .message-content { background: #2563eb; color: white; border-top-right-radius: 0.25rem; }
    .assistant .message-content { background: white; color: #1e293b; border: 1px solid #e2e8f0; border-top-left-radius: 0.25rem; box-shadow: 0 1px 2px rgba(0,0,0,0.05); }
    .text-content :global(p) { margin-top: 0; margin-bottom: 0.75rem; }
    .text-content :global(p:last-child) { margin-bottom: 0; }
    .text-content :global(pre) { background: #1e293b; color: #e2e8f0; padding: 1rem; border-radius: 0.5rem; overflow-x: auto; margin: 1rem 0; }
    .text-content :global(code) { font-family: monospace; background: rgba(0,0,0,0.05); padding: 0.2rem 0.4rem; border-radius: 0.25rem; }
    .citations-container { margin-top: 1rem; padding-top: 1rem; border-top: 1px solid #e2e8f0; }
    .citations-container h4 { margin: 0 0 0.75rem 0; font-size: 0.875rem; color: #64748b; }
    .citation-cards { display: flex; flex-direction: column; gap: 0.75rem; }
    .citation-card { background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 0.5rem; padding: 0.75rem; font-size: 0.85rem; }
    .citation-header { display: flex; justify-content: space-between; margin-bottom: 0.5rem; color: #475569; font-weight: 600; }
    .citation-body { color: #64748b; margin-bottom: 0.5rem; line-height: 1.4; }
    .source-link { color: #2563eb; text-decoration: none; font-weight: 500; display: inline-block; }
    .source-link:hover { text-decoration: underline; }
    .chat-input-container { padding: 1.5rem; background: white; border-top: 1px solid #e2e8f0; display: flex; gap: 1rem; align-items: flex-end; }
    textarea { flex: 1; padding: 0.75rem 1rem; border: 1px solid #cbd5e1; border-radius: 0.5rem; resize: none; font-family: inherit; font-size: 0.95rem; outline: none; transition: border-color 0.2s; }
    textarea:focus { border-color: #2563eb; }
    .send-btn { padding: 0.75rem 1.5rem; background: #2563eb; color: white; border: none; border-radius: 0.5rem; font-weight: 600; cursor: pointer; transition: background 0.2s; height: 100%; }
    .send-btn:hover:not(:disabled) { background: #1d4ed8; }
    .send-btn:disabled { opacity: 0.5; cursor: not-allowed; }
    .loading-indicator { display: flex; gap: 0.25rem; align-items: center; padding: 1rem; width: 60px; margin-left: 3rem; }
    .dot { width: 8px; height: 8px; background: #94a3b8; border-radius: 50%; animation: bounce 1.4s infinite ease-in-out both; }
    .dot:nth-child(1) { animation-delay: -0.32s; }
    .dot:nth-child(2) { animation-delay: -0.16s; }
    @keyframes bounce { 0%, 80%, 100% { transform: scale(0); } 40% { transform: scale(1); } }
  `]
})
export class ChatComponent implements AfterViewChecked {
  isStreamMode = true;
  currentInput = '';
  messages: ChatMessage[] = [];
  isLoading = false;
  sessionId: string | undefined;

  @ViewChild('scrollMe') private myScrollContainer!: ElementRef;
  private chatService = inject(ChatService);
  roleService = inject(RoleService);
  private sanitizer = inject(DomSanitizer);

  async parseMarkdown(text: string): Promise<SafeHtml> {
    const html = await marked.parse(text);
    return this.sanitizer.bypassSecurityTrustHtml(html);
  }

  ngAfterViewChecked() {
    this.scrollToBottom();
  }

  newChat() {
    this.messages = [];
    this.sessionId = undefined;
  }

  scrollToBottom(): void {
    try {
      this.myScrollContainer.nativeElement.scrollTop = this.myScrollContainer.nativeElement.scrollHeight;
    } catch(err) { }
  }

  onEnter(event: Event) {
    if ((event as KeyboardEvent).shiftKey) return;
    event.preventDefault();
    this.sendMessage();
  }

  async sendMessage() {
    if (!this.currentInput.trim() || this.isLoading) return;

    const userMessage = this.currentInput.trim();
    this.currentInput = '';
    
    const userHtml = await this.parseMarkdown(userMessage);
    this.messages.push({ role: 'user', content: userMessage, safeHtml: userHtml });
    
    this.isLoading = true;

    if (this.isStreamMode) {
      await this.handleStreamChat(userMessage);
    } else {
      this.handleSyncChat(userMessage);
    }
  }

  handleSyncChat(query: string) {
    this.chatService.syncChat({ query, sessionId: this.sessionId }).subscribe({
      next: async (res) => {
        this.sessionId = res.sessionId;
        const html = await this.parseMarkdown(res.answer);
        this.messages.push({
          role: 'assistant',
          content: res.answer,
          safeHtml: html,
          citations: res.citations
        });
        this.isLoading = false;
      },
      error: (err) => {
        console.error(err);
        this.messages.push({ role: 'assistant', content: 'Sorry, an error occurred communicating with the server.' });
        this.isLoading = false;
      }
    });
  }

  async handleStreamChat(message: string) {
    try {
      const role = this.roleService.currentRole();
      // Use any to access private baseUrl since we inject HttpClient via service
      // But it's better to just use environment directly. Let's fix that.
      
      const baseUrl = (this.chatService as any).baseUrl;
      const response = await fetch(`${baseUrl}/ai/passport/chat/async`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-User-Role': role
        },
        body: JSON.stringify({ query: message, sessionId: this.sessionId })
      });

      if (!response.ok || !response.body) {
        throw new Error('Network response was not ok');
      }

      const reader = response.body.getReader();
      const decoder = new TextDecoder();
      
      const assistantMessage: ChatMessage = { role: 'assistant', content: '', citations: [] };
      this.messages.push(assistantMessage);
      this.isLoading = false; 

      let buffer = '';

      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        
        buffer += decoder.decode(value, { stream: true });
        
        const parts = buffer.split('\n\n');
        buffer = parts.pop() || '';
        
        for (const part of parts) {
          if (part.startsWith('data:')) {
            const dataStr = part.substring(5).trim();
            if (dataStr) {
              try {
                const event = JSON.parse(dataStr);
                if (event.event === 'token') {
                  assistantMessage.content += event.data;
                  assistantMessage.safeHtml = await this.parseMarkdown(assistantMessage.content);
                } else if (event.event === 'citations') {
                  assistantMessage.citations = event.data;
                } else if (event.event === 'complete') {
                  if (event.sessionId) {
                     this.sessionId = event.sessionId;
                  }
                } else if (event.event === 'error') {
                   assistantMessage.content += '\n\n**Error:** ' + event.data;
                   assistantMessage.safeHtml = await this.parseMarkdown(assistantMessage.content);
                }
              } catch (e) {
                // Ignore parse errors for incomplete JSON or different format
              }
            }
          }
        }
      }
    } catch (err) {
      console.error(err);
      this.messages.push({ role: 'assistant', content: 'Sorry, a streaming error occurred.' });
      this.isLoading = false;
    }
  }
}
