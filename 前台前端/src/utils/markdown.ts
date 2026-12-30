import MarkdownIt from 'markdown-it'
import markdownItSub from 'markdown-it-sub'
import markdownItSup from 'markdown-it-sup'
import hljs from 'highlight.js'

// md-editor-v3 compatible admonition plugin
function admonitionPlugin(md: MarkdownIt) {
  const prefix = 'md'

  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  md.renderer.rules.admonition_open = function (tokens: any[], idx: number) {
    const token = tokens[idx]
    return `<div class="${prefix}-admonition ${prefix}-admonition-${token.info}">`
  }
  md.renderer.rules.admonition_title_open = function () {
    return `<div class="${prefix}-admonition-title">`
  }
  md.renderer.rules.admonition_title_close = function () {
    return '</div>'
  }
  md.renderer.rules.admonition_close = function () {
    return '</div>'
  }

  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  md.block.ruler.before('code', 'admonition', (state: any, startLine: number, _closingLine: number, _silent: boolean) => {
    const pos = state.bMarks[startLine] + state.tShift[startLine]
    const max = state.eMarks[startLine]

    if (state.src.charCodeAt(pos) !== 0x3a /* : */) return false

    const lineText = state.src.slice(pos, max)
    if (!lineText.startsWith(':::')) return false

    const markup = lineText.slice(3).trim()
    if (!markup) return false

    const parts = markup.split(/\s+/)
    const type = parts[0]
    const title = parts.length > 1 ? parts.slice(1).join(' ') : ''

    let nextLine = startLine + 1
    let closingLine = -1

    for (; nextLine < state.lineMax; nextLine++) {
      const nextPos = state.bMarks[nextLine] + state.tShift[nextLine]
      const nextMax = state.eMarks[nextLine]
      const nextText = state.src.slice(nextPos, nextMax).trim()

      if (nextText === ':::') {
        closingLine = nextLine
        break
      }
    }

    if (closingLine === -1) return false

    const oldParent = state.parentType
    const oldLineMax = state.lineMax
    state.parentType = 'admonition'

    let openToken = state.push('admonition_open', 'div', 1)
    openToken.markup = ':::'
    openToken.info = type
    openToken.block = true

    if (title) {
      const titleOpen = state.push('admonition_title_open', 'div', 1)
      titleOpen.markup = ':::'
      titleOpen.block = true

      const titleInline = state.push('inline', '', 0)
      titleInline.content = title
      titleInline.children = []

      const titleClose = state.push('admonition_title_close', 'div', -1)
      titleClose.block = true
    }

    state.line = startLine + 1
    state.lineMax = closingLine

    state.md.block.tokenize(state, state.line, state.lineMax)

    state.lineMax = oldLineMax
    state.parentType = oldParent

    state.push('admonition_close', 'div', -1)

    state.line = closingLine + 1
    return true
  })
}

// Code block wrapper: adds header with language label, copy & collapse buttons
function codeBlockWrapperPlugin(md: MarkdownIt) {
  const defaultFence = md.renderer.rules.fence!
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  md.renderer.rules.fence = function (tokens: any[], idx: number, options: any, env: any, slf: any) {
    const token = tokens[idx]
    const lang = token.info?.trim().split(/\s+/)[0] || ''
    const code = defaultFence(tokens, idx, options, env, slf)
    const langLabel = lang || 'code'

    return `<div class="code-block-wrapper">
      <div class="code-block-header">
        <span class="code-block-lang">${langLabel}</span>
        <div class="code-block-actions">
          <button class="code-block-btn code-block-collapse-btn" title="折叠代码" data-action="collapse">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="6 9 12 15 18 9"/></svg>
          </button>
          <button class="code-block-btn code-block-copy-btn" title="复制代码" data-action="copy">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>
          </button>
        </div>
      </div>
      ${code}
    </div>`
  }
}

// Code highlighting: map language names to highlight.js
function highlightCode(str: string, lang: string): string {
  if (lang && hljs.getLanguage(lang)) {
    try {
      return hljs.highlight(str, { language: lang, ignoreIllegals: true }).value
    } catch (_) {}
  }
  return md.utils.escapeHtml(str)
}

const md = new MarkdownIt({
  html: true,
  breaks: true,
  linkify: true,
  highlight: highlightCode,
})

md.use(markdownItSub)
md.use(markdownItSup)
md.use(admonitionPlugin)
md.use(codeBlockWrapperPlugin)

export function renderMarkdown(content: string): string {
  return md.render(content)
}

export default md
