(ns re-viem.effects
  "re-frame effects for viem-based blockchain interaction.
   Drop-in replacement for district0x re-frame-web3-fx,
   but using viem instead of web3.js."
  (:require [re-frame.core :as rf]
            [re-viem.core :as core]
            ["viem" :as viem]))

;; ── :viem/call ───────────────────────────────────────────────
;; Read contract state (view/pure functions).
;;
;; Usage in re-frame event handler:
;;   {:viem/call {:client @(rf/subscribe [:viem/client])
;;                :fns [{:address "0x..."
;;                       :abi some-abi
;;                       :fn-name :balanceOf
;;                       :args ["0x..."]
;;                       :on-success [:got-balance]
;;                       :on-error [:balance-failed]}]}}

(rf/reg-fx
 :viem/call
 (fn [{:keys [client fns]}]
   (doseq [{:keys [fn-name args on-success on-error]
            :as call-spec} (remove nil? fns)]
     (-> (core/read-contract! client call-spec)
         (.then (fn [result]
                  (when on-success
                    (rf/dispatch (vec (concat on-success [result call-spec])))))
                (fn [err]
                  (when on-error
                    (rf/dispatch (vec (concat on-error [err call-spec]))))))))))

;; ── :viem/send ───────────────────────────────────────────────
;; Write to a contract (state-changing functions).
;;
;; Usage:
;;   {:viem/send {:client @(rf/subscribe [:viem/wallet-client])
;;                :fns [{:address "0x..."
;;                       :abi some-abi
;;                       :fn-name :approve
;;                       :args ["0x...", 100]
;;                       :account "0x..."
;;                       :on-tx-hash [:tx-sent]
;;                       :on-tx-success [:tx-confirmed]
;;                       :on-tx-error [:tx-failed]}]}}

(rf/reg-fx
 :viem/send
 (fn [{:keys [client fns]}]
   (doseq [{:keys [address abi fn-name args account
                   on-tx-hash on-tx-receipt on-tx-success on-tx-error]
            :as send-spec} (remove nil? fns)]
     (let [watch-receipt? (or on-tx-receipt on-tx-success on-tx-error)]
       (-> (core/write-contract! client send-spec)
           (.then (fn [tx-hash]
                    (when on-tx-hash
                      (rf/dispatch (vec (concat on-tx-hash [tx-hash send-spec]))))
                    (when watch-receipt?
                      (-> (core/wait-for-tx-receipt client tx-hash)
                          (.then (fn [receipt]
                                   (let [rc (js->clj receipt :keywordize-keys true)
                                         status (:status rc)]
                                     (when on-tx-receipt
                                       (rf/dispatch (vec (concat on-tx-receipt [rc send-spec]))))
                                     (when (and on-tx-success (= status "success"))
                                       (rf/dispatch (vec (concat on-tx-success [rc send-spec]))))
                                     (when (and on-tx-error (not= status "success"))
                                       (rf/dispatch (vec (concat on-tx-error [rc send-spec]))))))
                                (fn [err]
                                  (when on-tx-error
                                    (rf/dispatch (vec (concat on-tx-error [(js->clj err :keywordize-keys true) send-spec]))))))))
                  (fn [err]
                    (when on-tx-error
                      (rf/dispatch (vec (concat on-tx-error [(js->clj err :keywordize-keys true) send-spec]))))))))))))

;; ── :viem/get-balances ──────────────────────────────────────

(rf/reg-fx
 :viem/get-balances
 (fn [{:keys [client addresses]}]
   (doseq [{:keys [address on-success on-error]} addresses]
     (-> (core/get-balance client address)
         (.then (fn [balance]
                  (when on-success
                    (rf/dispatch (vec (concat on-success [balance address])))))
                (fn [err]
                  (when on-error
                    (rf/dispatch (vec (concat on-error [err address]))))))))))

;; ── :viem/watch-blocks ──────────────────────────────────────

(def ^:private block-watchers (atom {}))

(rf/reg-fx
 :viem/watch-blocks
 (fn [{:keys [client id on-success on-error interval-ms]
      :or {interval-ms 12000}}]
   (when-let [old-timer (get @block-watchers id)]
     (js/clearInterval old-timer))
   (let [timer (js/setInterval
                (fn []
                  (-> (core/get-block-number client)
                      (.then (fn [block]
                               (when on-success
                                 (rf/dispatch (vec (concat on-success [block id])))))
                            (fn [err]
                              (when on-error
                                (rf/dispatch (vec (concat on-error [err id]))))))))
                interval-ms)]
     (swap! block-watchers assoc id timer))))

(rf/reg-fx
 :viem/stop-watching-blocks
 (fn [{:keys [ids]}]
   (doseq [id ids]
     (when-let [timer (get @block-watchers id)]
       (js/clearInterval timer)
       (swap! block-watchers dissoc id)))))
