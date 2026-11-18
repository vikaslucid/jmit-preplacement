import { Fragment } from 'react';

/**
 * A small, safe markdown renderer for handouts. It builds React elements (never raw HTML), so text typed by a
 * teacher cannot inject scripts. Supported: ## / ### headings, paragraphs, - bullet lists, 1. numbered lists,
 * > quotes, ``` code blocks, **bold**, *italic* and `inline code`.
 */
export default function Markdown({ text }) {
  const blocks = parse(text || '');
  return (
    <div className="md">
      {blocks.map((b, i) => <Block key={i} b={b} />)}
    </div>
  );
}

function parse(text) {
  const lines = text.replace(/\r\n?/g, '\n').split('\n');
  const out = [];
  let i = 0;
  while (i < lines.length) {
    const line = lines[i];
    if (line.trim() === '') { i++; continue; }
    if (line.startsWith('```')) {
      const code = [];
      i++;
      while (i < lines.length && !lines[i].startsWith('```')) code.push(lines[i++]);
      i++;
      out.push({ type: 'code', text: code.join('\n') });
      continue;
    }
    const h = /^(#{1,3})\s+(.*)$/.exec(line);
    if (h) { out.push({ type: 'h', level: h[1].length, text: h[2] }); i++; continue; }
    if (/^>\s?/.test(line)) {
      const q = [];
      while (i < lines.length && /^>\s?/.test(lines[i])) q.push(lines[i++].replace(/^>\s?/, ''));
      out.push({ type: 'quote', text: q.join(' ') });
      continue;
    }
    if (/^[-*]\s+/.test(line) || /^\d+\.\s+/.test(line)) {
      const ordered = /^\d+\./.test(line);
      const items = [];
      while (i < lines.length && (ordered ? /^\d+\.\s+/ : /^[-*]\s+/).test(lines[i])) {
        items.push(lines[i++].replace(ordered ? /^\d+\.\s+/ : /^[-*]\s+/, ''));
      }
      out.push({ type: ordered ? 'ol' : 'ul', items });
      continue;
    }
    const para = [];
    while (i < lines.length && lines[i].trim() !== '' && !/^(#{1,3}\s|```|>|[-*]\s|\d+\.\s)/.test(lines[i])) para.push(lines[i++]);
    out.push({ type: 'p', text: para.join(' ') });
  }
  return out;
}

function Block({ b }) {
  switch (b.type) {
    case 'h': {
      const Tag = b.level === 1 ? 'h2' : b.level === 2 ? 'h3' : 'h4';
      return <Tag><Inline text={b.text} /></Tag>;
    }
    case 'code': return <pre className="code">{b.text}</pre>;
    case 'quote': return <blockquote><Inline text={b.text} /></blockquote>;
    case 'ul': return <ul>{b.items.map((t, i) => <li key={i}><Inline text={t} /></li>)}</ul>;
    case 'ol': return <ol>{b.items.map((t, i) => <li key={i}><Inline text={t} /></li>)}</ol>;
    default: return <p><Inline text={b.text} /></p>;
  }
}

/** **bold**, *italic* and `code` inside one line of text. */
function Inline({ text }) {
  const parts = text.split(/(\*\*[^*]+\*\*|`[^`]+`|\*[^*]+\*)/g);
  return (
    <>
      {parts.map((p, i) => {
        if (/^\*\*[^*]+\*\*$/.test(p)) return <b key={i}>{p.slice(2, -2)}</b>;
        if (/^`[^`]+`$/.test(p)) return <code key={i}>{p.slice(1, -1)}</code>;
        if (/^\*[^*]+\*$/.test(p)) return <i key={i}>{p.slice(1, -1)}</i>;
        return <Fragment key={i}>{p}</Fragment>;
      })}
    </>
  );
}
