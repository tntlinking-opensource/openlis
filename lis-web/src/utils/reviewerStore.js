import { defineStore } from "pinia"
import { ref } from "vue"

const readCurrentUser = () => {
  try {
    return JSON.parse(localStorage.getItem("user") || "{}")
  } catch (error) {
    return {}
  }
}

const normalizeReviewer = (reviewer) => {
  const code = reviewer?.code || reviewer?.czydm || reviewer?.username || ""
  const name = reviewer?.name || reviewer?.czyxm || reviewer?.displayName || code || "\u5f53\u524d\u64cd\u4f5c\u4eba"
  return { code, name }
}

const storageKey = (code) => `reviewer-defaults:${code || "anonymous"}`

const currentUserCode = (user) => user?.czydm || user?.username || user?.code || ""

export const useReviewerStore = defineStore("reviewer-selection", () => {
  const firstReviewer = ref(normalizeReviewer(null))
  const secondReviewer = ref(normalizeReviewer(null))
  let activeStorageKey = ""

  const initialize = () => {
    const currentUser = readCurrentUser()
    const defaultReviewer = normalizeReviewer(currentUser)
    activeStorageKey = storageKey(currentUserCode(currentUser))
    let remembered = null
    try {
      const raw = localStorage.getItem(activeStorageKey)
      remembered = raw ? JSON.parse(raw) : null
    } catch (error) {
      remembered = null
    }
    const rememberedFirst = normalizeReviewer(remembered?.firstReviewer || remembered?.reviewer || defaultReviewer)
    const rememberedSecond = normalizeReviewer(remembered?.secondReviewer || remembered?.reviewer || defaultReviewer)
    firstReviewer.value = { ...rememberedFirst }
    secondReviewer.value = { ...rememberedSecond }
  }

  const rememberCurrentReviewers = () => {
    if (!activeStorageKey) {
      activeStorageKey = storageKey(currentUserCode(readCurrentUser()))
    }
    try {
      localStorage.setItem(activeStorageKey, JSON.stringify({
        firstReviewer: { ...firstReviewer.value },
        secondReviewer: { ...secondReviewer.value },
        rememberedAt: Date.now()
      }))
    } catch (error) {
      // Ignore storage failures; the in-memory selection remains active.
    }
  }

  const applyReviewer = (stage, reviewer, remember) => {
    const nextReviewer = normalizeReviewer(reviewer)
    if (stage === "FIRST") {
      firstReviewer.value = { ...nextReviewer }
    } else {
      secondReviewer.value = { ...nextReviewer }
    }
    if (remember) {
      rememberCurrentReviewers()
    }
  }

  const applyReviewers = ({ firstReviewer: nextFirst, secondReviewer: nextSecond, remember }) => {
    if (nextFirst) {
      firstReviewer.value = { ...normalizeReviewer(nextFirst) }
    }
    if (nextSecond) {
      secondReviewer.value = { ...normalizeReviewer(nextSecond) }
    }
    if (remember) {
      rememberCurrentReviewers()
    }
  }

  initialize()

  return {
    firstReviewer,
    secondReviewer,
    initialize,
    applyReviewer,
    applyReviewers
  }
})
