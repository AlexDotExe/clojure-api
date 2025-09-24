(ns clojure-api.core
  (:require [compojure.core :refer :all]
            [compojure.route :as route]
            [ring.adapter.jetty :refer [run-jetty]]
            [ring.util.response :refer [response status]]
            [cheshire.core :as json]))

(ns clojure-api.core
  (:require [compojure.core :refer :all]
            [compojure.route :as route]
            [ring.adapter.jetty :refer [run-jetty]]
            [cheshire.core :as json]))

;; Shared state
(def todos (atom
  [{:id 1 :title "Learn Clojure" :completed false}
   {:id 2 :title "Build CRUD API" :completed false}]))

(defn json-response
  [data & [status-code]]
  {:status (or status-code 200)
   :headers {"Content-Type" "application/json"}
   :body (json/generate-string data)})

(defroutes app-routes
  (GET "/todos" []
    (json-response @todos))

  (GET "/todos/:id" [id]
    (if-let [todo (first (filter #(= (:id %) (Integer/parseInt id)) @todos))]
      (json-response todo)
      (json-response {:error "Not found"} 404)))

  (POST "/todos" {body :body}
    (let [parsed (json/parse-string (slurp body) true)
          new-todo (assoc parsed :id (System/currentTimeMillis) :completed false)]
      (swap! todos conj new-todo)
      (json-response new-todo 201)))

  (PUT "/todos/:id" {body :body params :params}
    (let [id (Integer/parseInt (:id params))
          parsed (json/parse-string (slurp body) true)]
      (if-let [idx (first (keep-indexed #(when (= (:id %2) id) %1) @todos))]
        (do
          (swap! todos assoc idx (merge (nth @todos idx) parsed))
          (json-response (nth @todos idx)))
        (json-response {:error "Not found"} 404))))

  (DELETE "/todos/:id" [id]
    (let [id (Integer/parseInt id)]
      (if (some #(= (:id %) id) @todos)
        (do
          (swap! todos #(vec (remove (fn [t] (= (:id t) id)) %)))
          (json-response {:success true}))
        (json-response {:error "Not found"} 404))))

  (route/not-found (json/generate-string {:error "Route not found"})))

(defn -main [& _]
  (println "🚀 Starting server on http://localhost:3000")
  (run-jetty app-routes {:port 3000 :join? false}))
