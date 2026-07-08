(ns re-viem.test-helpers)

(defn resolved-promise [value]
  (js/Promise.resolve value))

(defn rejected-promise [value]
  (js/Promise.reject value))

(defn next-tick [f]
  (js/setTimeout f 0))
