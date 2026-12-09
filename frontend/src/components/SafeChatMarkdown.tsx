import { Fragment, type ReactNode } from 'react';

function renderInlineBold(text: string, keyPrefix: string): ReactNode[] {
  const parts = text.split(/(\*\*[^*\n]+\*\*)/g);
  return parts
    .filter((part) => part.length > 0)
    .map((part, idx) => {
      if (part.startsWith('**') && part.endsWith('**') && part.length > 4) {
        return (
          <strong key={`${keyPrefix}-b-${idx}`} className="font-semibold">
            {part.slice(2, -2)}
          </strong>
        );
      }
      return <Fragment key={`${keyPrefix}-t-${idx}`}>{part}</Fragment>;
    });
}

type Block =
  | { type: 'ul'; items: string[] }
  | { type: 'ol'; items: string[] }
  | { type: 'heading'; text: string }
  | { type: 'paragraph'; lines: string[] };

function parseMarkdownBlocks(raw: string): Block[] {
  const lines = raw.replace(/\r\n/g, '\n').split('\n');
  const blocks: Block[] = [];
  let currentParagraph: string[] = [];
  let currentList: { type: 'ul' | 'ol'; items: string[] } | null = null;

  const flushParagraph = () => {
    if (currentParagraph.length > 0) {
      blocks.push({ type: 'paragraph', lines: currentParagraph });
      currentParagraph = [];
    }
  };

  const flushList = () => {
    if (currentList) {
      blocks.push(currentList);
      currentList = null;
    }
  };

  for (const line of lines) {
    const trimmed = line.trim();
    if (!trimmed) {
      flushParagraph();
      flushList();
      continue;
    }

    const ulMatch = /^\s*[-*]\s+(.+)$/.exec(line);
    if (ulMatch) {
      flushParagraph();
      if (currentList?.type !== 'ul') {
        flushList();
        currentList = { type: 'ul', items: [] };
      }
      currentList.items.push(ulMatch[1]);
      continue;
    }

    const olMatch = /^\s*\d+\.\s+(.+)$/.exec(line);
    if (olMatch) {
      flushParagraph();
      if (currentList?.type !== 'ol') {
        flushList();
        currentList = { type: 'ol', items: [] };
      }
      currentList.items.push(olMatch[1]);
      continue;
    }

    const headingMatch = /^\s*#{1,6}\s+(.+)$/.exec(line);
    if (headingMatch) {
      flushParagraph();
      flushList();
      blocks.push({ type: 'heading', text: headingMatch[1] });
      continue;
    }

    flushList();
    currentParagraph.push(trimmed);
  }

  flushParagraph();
  flushList();
  return blocks;
}

/**
 * Renders safe basic markdown (bold, short bullet/numbered lists, line breaks)
 * strictly as React elements so raw HTML is always escaped as literal text.
 */
export function SafeChatMarkdown({ text }: { text: string }) {
  const blocks = parseMarkdownBlocks(text);

  return (
    <div className="space-y-1.5 break-words">
      {blocks.map((block, bIdx) => {
        if (block.type === 'ul') {
          return (
            <ul key={`b-${bIdx}`} className="list-disc pl-4 space-y-0.5">
              {block.items.map((item, iIdx) => (
                <li key={`b-${bIdx}-li-${iIdx}`}>{renderInlineBold(item, `b-${bIdx}-li-${iIdx}`)}</li>
              ))}
            </ul>
          );
        }
        if (block.type === 'ol') {
          return (
            <ol key={`b-${bIdx}`} className="list-decimal pl-4 space-y-0.5">
              {block.items.map((item, iIdx) => (
                <li key={`b-${bIdx}-li-${iIdx}`}>{renderInlineBold(item, `b-${bIdx}-li-${iIdx}`)}</li>
              ))}
            </ol>
          );
        }
        if (block.type === 'heading') {
          return (
            <p key={`b-${bIdx}`} className="font-semibold">
              {renderInlineBold(block.text, `b-${bIdx}-h`)}
            </p>
          );
        }
        return (
          <p key={`b-${bIdx}`}>
            {block.lines.map((line, lIdx) => (
              <Fragment key={`b-${bIdx}-l-${lIdx}`}>
                {lIdx > 0 && <br />}
                {renderInlineBold(line, `b-${bIdx}-l-${lIdx}`)}
              </Fragment>
            ))}
          </p>
        );
      })}
    </div>
  );
}
