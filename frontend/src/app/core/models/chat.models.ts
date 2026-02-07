export enum ChatAction {
  EXPLAIN = 'EXPLAIN',
  GENERATE = 'GENERATE',
  REVIEW = 'REVIEW',
  OPTIMIZE = 'OPTIMIZE',
  COMPLEXITY = 'COMPLEXITY',
  ERROR_EXPLAIN = 'ERROR_EXPLAIN',
  GENERAL = 'GENERAL'
}

export interface ChatRequest {
  sessionId?: string;
  code: string;
  language?: string;
  action: ChatAction;
  errorMessage?: string;
  userMessage?: string;
}

export interface TokenUsage {
  promptTokens: number;
  completionTokens: number;
  totalTokens: number;
}

export interface ChatResponse {
  sessionId: string;
  response: string;
  detectedLanguage?: string;
  tokenUsage?: TokenUsage;
  success: boolean;
  errorMessage?: string;
}

export interface Message {
  id: string;
  role: 'user' | 'assistant' | 'system';
  content: string;
  code?: string;
  language?: string;
  action?: ChatAction;
  timestamp: Date;
  isStreaming?: boolean;
}

export interface ProviderInfo {
  active: string;
  available: string[];
}
