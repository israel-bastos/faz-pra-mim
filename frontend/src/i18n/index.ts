import { ptBR } from './pt-BR';

export enum Language {
  PORTUGUESE_BRAZIL = 'pt-BR',
}

type MessageCatalog = typeof ptBR;

const catalogs: Record<Language, MessageCatalog> = {
  [Language.PORTUGUESE_BRAZIL]: ptBR,
};

export function getMessageCatalog(language: Language = Language.PORTUGUESE_BRAZIL) {
  return catalogs[language];
}

export { message } from './pt-BR';
