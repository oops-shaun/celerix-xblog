// src/stores/toc.ts
import { defineStore } from 'pinia'
import { ref } from 'vue'

export interface TocItem {
    id: string
    text: string
    level: number
}

export const useTocStore = defineStore('toc', () => {
    const tocList = ref<TocItem[]>([])

    const setToc = (list: TocItem[]) => {
        tocList.value = list
    }

    const clearToc = () => {
        tocList.value = []
    }

    return { tocList, setToc, clearToc }
})