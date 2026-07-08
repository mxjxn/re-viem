(ns re-viem.spec
  (:require [cljs.spec.alpha :as s]))

(defn- hex-of-length? [s n]
  (and (string? s)
       (= (+ 2 n) (count s))
       (= "0x" (subs s 0 2))
       (boolean (re-matches #"[0-9a-fA-F]+" (subs s 2)))))

(s/def :re-viem/abi (s/and vector? (s/coll-of string? :kind vector? :min-count 1)))
(s/def :re-viem/address #(hex-of-length? % 40))
(s/def :re-viem/tx-hash #(hex-of-length? % 64))

(s/def :re-viem/fn-name (s/or :keyword keyword? :string string?))
(s/def :re-viem/args (s/coll-of any? :kind vector?))
(s/def :re-viem/client object?)
(s/def :re-viem/account :re-viem/address)
(s/def :re-viem/on-success vector?)
(s/def :re-viem/on-error vector?)
(s/def :re-viem/on-tx-hash vector?)
(s/def :re-viem/on-tx-receipt vector?)
(s/def :re-viem/on-tx-success vector?)
(s/def :re-viem/on-tx-error vector?)

(s/def :re-viem/public-client object?)
(s/def :re-viem/wallet-client object?)

(s/def :re-viem/call-spec
  (s/keys :req-un [:re-viem/address :re-viem/abi :re-viem/fn-name]
          :opt-un [:re-viem/args :re-viem/on-success :re-viem/on-error]))

(s/def :re-viem/send-spec
  (s/keys :req-un [:re-viem/address :re-viem/abi :re-viem/fn-name :re-viem/account]
          :opt-un [:re-viem/args
                   :re-viem/on-tx-hash
                   :re-viem/on-tx-receipt
                   :re-viem/on-tx-success
                   :re-viem/on-tx-error]))

(s/def :re-viem/balance (s/or :bigint bigint? :number number? :map map?))
(s/def :re-viem/tx-receipt (s/and map? #(contains? % :status)))

(s/def :re-viem/call-fns (s/coll-of :re-viem/call-spec :kind vector?))
(s/def :re-viem/send-fns (s/coll-of :re-viem/send-spec :kind vector?))
(s/def :re-viem/balance-request
  (s/keys :req-un [:re-viem/address]
          :opt-un [:re-viem/on-success :re-viem/on-error]))

(s/def :re-viem/call-effect
  (s/keys :req-un [:re-viem/client :re-viem/call-fns]))

(s/def :re-viem/send-effect
  (s/keys :req-un [:re-viem/client :re-viem/send-fns]))

(s/def :re-viem/get-balances-effect
  (s/keys :req-un [:re-viem/client]
          :opt-un [:re-viem/addresses]))

(s/def :re-viem/addresses (s/coll-of :re-viem/balance-request :kind vector?))

(s/def :re-viem/watch-blocks-effect
  (s/keys :req-un [:re-viem/client]
          :opt-un [:re-viem/id :re-viem/on-success :re-viem/on-error :re-viem/interval-ms]))

(s/def :re-viem/id keyword?)
(s/def :re-viem/interval-ms pos-int?)
