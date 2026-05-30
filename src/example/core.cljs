(ns example.core
  "Minimal demo: create public client, read a contract on Base."
  (:require [re-frame.core :as rf]
            [re-viem.core :as viem]
            [re-viem.effects]
            [re-viem.events]
            [re-viem.subs]))

;; ── Simple ABI for a known contract on Base (USDC) ──────────

(def usdc-address "0x833589fCD6eDb6E08f4c7C32D4f71b54bdA02913")

(def usdc-abi
  ["function balanceOf(address) view returns (uint256)"
   "function decimals() view returns (uint8)"
   "function symbol() view returns (string)"
   "function name() view returns (string)"])

(def vitalk-address "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045")

;; ── Re-frame setup ──────────────────────────────────────────

(defn- init-db []
  {::viem/client nil
   ::viem/connected? false})

(defn- init-handlers []
  (rf/reg-event-db
   :initialize
   (fn [_ _] (init-db)))

  (rf/reg-event-fx
   :test/read-usdc
   (fn [{:keys [db]} _]
     (let [client (::viem/client db)]
       {:viem/call {:client client
                    :fns [{:address usdc-address
                           :abi usdc-abi
                           :fn-name "balanceOf"
                           :args [vitalk-address]
                           :on-success [:test/balance-result]
                           :on-error [:test/balance-error]}]}})))

  (rf/reg-event-db
   :test/balance-result
   (fn [db [_ balance]]
     (js/console.log "USDC balance (raw):" balance)
     (aset js/window "__balance" balance)
     db))

  (rf/reg-event-db
   :test/balance-error
   (fn [db [_ err]]
     (js/console.error "Balance read failed:" err)
     db))

  (rf/reg-event-fx
   :app/init
   (fn [{:keys [db]} _]
     (let [client (viem/create-public-client :base "https://mainnet.base.org")]
       {:db (assoc db ::viem/client client)
        :dispatch-n [[:initialize]
                     [:test/read-usdc]]}))))

(defn- init-subs []
  (rf/reg-sub
   ::viem/client
   (fn [db] (::viem/client db))))

(defn init []
  (js/console.log "re-viem example starting...")
  (init-handlers)
  (init-subs)
  (rf/dispatch-sync [:app/init]))
