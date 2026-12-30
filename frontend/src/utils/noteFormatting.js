export function shouldAddSpaceBeforeNoteSegment(segment, index) {
    return index > 0 &&
        !/^[\s.,!?;:)]/.test(segment.text ?? '')
}

export function getNoteParagraphs(content = []) {
    const paragraphs = [[]]

    content.forEach((segment) => {
        if (segment.text === '\n\n') {
            paragraphs.push([])
        } else {
            paragraphs[paragraphs.length - 1].push(segment)
        }
    })

    return paragraphs
}