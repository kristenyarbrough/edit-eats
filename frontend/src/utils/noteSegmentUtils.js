import { shouldAddSpaceBeforeNoteSegment } from './noteFormatting'

export function readNoteNode(node, formatting = {}) {
    if (node.nodeType === 3) {
        if (node.textContent) {
            return [{
                text: node.textContent,
                bold: formatting.bold || false,
                italic: formatting.italic || false,
                linkUrl: formatting.linkUrl || null
            }]
        }

        return []
    }

    if (node.nodeType !== 1) {
        return []
    }

    const tagName = node.tagName.toLowerCase()

    const childFormatting = {
        bold: formatting.bold || tagName === 'strong' || tagName === 'b',
        italic: formatting.italic || tagName === 'em' || tagName === 'i',
        linkUrl: tagName === 'a'
            ? node.getAttribute('href')
            : formatting.linkUrl
    }

    return Array.from(node.childNodes).flatMap((child) =>
        readNoteNode(child, childFormatting)
    )
}

export function createLinkNoteSegment(segments, start, end, linkText, linkUrl) {
    const updatedSegments = []
    let currentPosition = 0
    let linkInserted = false

    segments.forEach((segment, index) => {
        if (shouldAddSpaceBeforeNoteSegment(segment, index)) {
            currentPosition++
        }

        const segmentStart = currentPosition
        const segmentEnd = segmentStart + segment.text.length

        const overlapStart = Math.max(start, segmentStart)
        const overlapEnd = Math.min(end, segmentEnd)

        if (overlapStart >= overlapEnd) {
            updatedSegments.push(segment)
        } else {
            const localStart = overlapStart - segmentStart
            const localEnd = overlapEnd - segmentStart

            const before = segment.text.slice(0, localStart)
            const after = segment.text.slice(localEnd)

            if (before) {
                updatedSegments.push({ ...segment, text: before })
            }

            if (!linkInserted) {
                updatedSegments.push({
                    ...segment,
                    text: linkText,
                    linkUrl
                })
                linkInserted = true
            }

            if (after) {
                updatedSegments.push({ ...segment, text: after })
            }
        }

        currentPosition = segmentEnd
    })

    return updatedSegments
}