(ns re-viem.events-test
  (:require [cljs.test :refer-macros [deftest is use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :as rfdb]
            [re-viem.core :as core]
            [re-viem.events :as events]))

(def restore-re-frame-state (rf/make-restore-fn))

(use-fixtures :each
  (fn [f]
    (restore-re-frame-state)
    (reset! rfdb/app-db {})
    (f)
    (restore-re-frame-state)))

(deftest initialized-event-stores-client
  (let [client #js {:id "public-client"}]
    (rf/dispatch-sync [::events/initialized client])
    (is (= client (:viem/client @rfdb/app-db)))))

(deftest wallet-connected-event-stores-wallet-state
  (rf/dispatch-sync [::events/wallet-connected {:account "0x52908400098527886E0F7030069857D2E4169EE7"
                                                :chain-id 8453}])
  (is (= "0x52908400098527886E0F7030069857D2E4169EE7" (:viem/account @rfdb/app-db)))
  (is (= 8453 (:viem/chain-id @rfdb/app-db)))
  (is (= true (:viem/connected? @rfdb/app-db))))

(deftest wallet-disconnected-event-cleans-up-wallet-state
  (reset! rfdb/app-db {:viem/account "0x52908400098527886E0F7030069857D2E4169EE7"
                       :viem/chain-id 8453
                       :viem/connected? true})
  (rf/dispatch-sync [::events/wallet-disconnected])
  (is (nil? (:viem/account @rfdb/app-db)))
  (is (nil? (:viem/chain-id @rfdb/app-db)))
  (is (= false (:viem/connected? @rfdb/app-db))))

(deftest chain-changed-event-updates-chain-id
  (rf/dispatch-sync [::events/chain-changed 1])
  (is (= 1 (:viem/chain-id @rfdb/app-db))))

(deftest init-event-creates-client-and-dispatches-initialized
  (let [client #js {:id "client"}]
    (with-redefs [core/create-public-client (fn [chain-key rpc-url]
                                              (is (= :base chain-key))
                                              (is (= "https://mainnet.base.org" rpc-url))
                                              client)]
      (rf/dispatch-sync [::events/init {:chain-key :base
                                        :rpc-url "https://mainnet.base.org"}])
      (is (= client (:viem/client @rfdb/app-db))))))
