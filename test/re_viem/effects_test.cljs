(ns re-viem.effects-test
  (:require [cljs.test :refer-macros [deftest is async use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.registrar :as registrar]
            [re-viem.core :as core]
            [re-viem.effects]
            [re-viem.test-helpers :as helpers]))

(def restore-re-frame-state (rf/make-restore-fn))

(use-fixtures :each
  (fn [f]
    (restore-re-frame-state)
    (f)
    (restore-re-frame-state)))

(defn- fx-handler [id]
  (registrar/get-handler :fx id false))

(deftest viem-call-effect-dispatches-success
  (async done
    (let [dispatched (atom [])
          handler (fx-handler :viem/call)
          call-spec {:address "0x52908400098527886E0F7030069857D2E4169EE7"
                     :abi ["function decimals() view returns (uint8)"]
                     :fn-name "decimals"
                     :on-success [:call/success]}]
      (with-redefs [core/read-contract! (fn [_ _] (helpers/resolved-promise 18))
                    rf/dispatch (fn [event] (swap! dispatched conj event))]
        (handler {:client {} :fns [call-spec]})
        (helpers/next-tick
         (fn []
           (is (= [[:call/success 18 call-spec]] @dispatched))
           (done)))))))

(deftest viem-send-effect-dispatches-hash-and-receipt
  (async done
    (let [dispatched (atom [])
          handler (fx-handler :viem/send)
          send-spec {:address "0x52908400098527886E0F7030069857D2E4169EE7"
                     :abi ["function transfer(address,uint256)"]
                     :fn-name "transfer"
                     :args ["0x52908400098527886E0F7030069857D2E4169EE7" 1]
                     :account "0x52908400098527886E0F7030069857D2E4169EE7"
                     :on-tx-hash [:tx/hash]
                     :on-tx-success [:tx/success]}]
      (with-redefs [core/write-contract! (fn [_ _] (helpers/resolved-promise "0xaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"))
                    core/wait-for-tx-receipt (fn [_ _] (helpers/resolved-promise #js {:status "success" :blockNumber 1}))
                    rf/dispatch (fn [event] (swap! dispatched conj event))]
        (handler {:client {} :fns [send-spec]})
        (js/setTimeout
         (fn []
           (is (= :tx/hash (ffirst @dispatched)))
           (is (= :tx/success (-> @dispatched second first)))
           (done))
         10)))))

(deftest viem-get-balances-effect-dispatches-per-address
  (async done
    (let [dispatched (atom [])
          handler (fx-handler :viem/get-balances)
          req-a {:address "0x52908400098527886E0F7030069857D2E4169EE7" :on-success [:balance/success]}
          req-b {:address "0x8617E340B3D01FA5F11F306F4090FD50E238070D" :on-error [:balance/error]}]
      (with-redefs [core/get-balance (fn [_ address]
                                       (if (= address (:address req-a))
                                         (helpers/resolved-promise {:value 1})
                                         (helpers/rejected-promise {:message "boom"})))
                    rf/dispatch (fn [event] (swap! dispatched conj event))]
        (handler {:client {} :addresses [req-a req-b]})
        (js/setTimeout
         (fn []
           (is (= #{:balance/success :balance/error} (set (map first @dispatched))))
           (done))
         10)))))

(deftest viem-watch-blocks-effect-can-be-started-and-stopped
  (async done
    (let [dispatched (atom [])
          watch-handler (fx-handler :viem/watch-blocks)
          stop-handler (fx-handler :viem/stop-watching-blocks)]
      (with-redefs [core/get-block-number (fn [_] (helpers/resolved-promise 42))
                    rf/dispatch (fn [event] (swap! dispatched conj event))]
        (watch-handler {:client {} :id :watch/test :on-success [:block/tick] :interval-ms 1})
        (js/setTimeout
         (fn []
           (stop-handler {:ids [:watch/test]})
           (is (some #(= :block/tick (first %)) @dispatched))
           (done))
         20)))))
