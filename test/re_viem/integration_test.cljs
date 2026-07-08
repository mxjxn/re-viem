(ns re-viem.integration-test
  (:require [cljs.test :refer-macros [deftest is async use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :as rfdb]
            [re-viem.core :as core]
            [re-viem.effects]
            [re-viem.test-helpers :as helpers]))

(def restore-re-frame-state (rf/make-restore-fn))

(use-fixtures :each
  (fn [f]
    (restore-re-frame-state)
    (reset! rfdb/app-db {:retries 0})
    (f)
    (restore-re-frame-state)))

(deftest end-to-end-call-effect-flow
  (async done
    (rf/reg-event-db
     :it/call-success
     (fn [db [_ result _call-spec]]
       (assoc db :last-result result)))

    (rf/reg-event-fx
     :it/start-call
     (fn [_ _]
       {:viem/call {:client {}
                    :fns [{:address "0x52908400098527886E0F7030069857D2E4169EE7"
                           :abi ["function decimals() view returns (uint8)"]
                           :fn-name "decimals"
                           :on-success [:it/call-success]}]}}))

    (with-redefs [core/read-contract! (fn [_ _] (helpers/resolved-promise 18))]
      (rf/dispatch-sync [:it/start-call])
      (helpers/next-tick
       (fn []
         (is (= 18 (:last-result @rfdb/app-db)))
         (done))))))

(deftest send-effect-error-path-increments-retry-counter
  (async done
    (rf/reg-event-db
     :it/send-error
     (fn [db [_ err _send-spec]]
       (-> db
           (update :retries inc)
           (assoc :last-error err))))

    (rf/reg-event-fx
     :it/start-send
     (fn [_ _]
       {:viem/send {:client {}
                    :fns [{:address "0x52908400098527886E0F7030069857D2E4169EE7"
                           :abi ["function transfer(address,uint256)"]
                           :fn-name "transfer"
                           :args ["0x52908400098527886E0F7030069857D2E4169EE7" 1]
                           :account "0x52908400098527886E0F7030069857D2E4169EE7"
                           :on-tx-error [:it/send-error]}]}}))

    (with-redefs [core/write-contract! (fn [_ _] (helpers/rejected-promise #js {:message "rpc-failed"}))]
      (rf/dispatch-sync [:it/start-send])
      (helpers/next-tick
       (fn []
         (is (= 1 (:retries @rfdb/app-db)))
         (is (= "rpc-failed" (get-in @rfdb/app-db [:last-error :message])))
         (done))))))

(deftest state-is-cleaned-between-tests
  (is (nil? (:last-result @rfdb/app-db)))
  (is (= 0 (:retries @rfdb/app-db))))
