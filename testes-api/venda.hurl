POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 5001, "preco": 59.90}
HTTP 201

POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 5002, "preco": 69.90}
HTTP 201

PUT {{base}}/loja/produto/5001/entrada
Content-Type: application/json
{"quantidade": 15}
HTTP 200

PUT {{base}}/loja/produto/5002/entrada
Content-Type: application/json
{"quantidade": 8}
HTTP 200

# exemplo da especificação
POST {{base}}/loja/venda
Content-Type: application/json
{"itens": [{"codigo": 5001, "quantidade": 2}, {"codigo": 5002, "quantidade": 1}]}
HTTP 201
[Asserts]
jsonpath "$.total" == 189.7
jsonpath "$.itens" count == 2
jsonpath "$.itens[0].subtotal" == 119.8
jsonpath "$.itens[0].estoque" == 13
jsonpath "$.itens[1].subtotal" == 69.9
jsonpath "$.itens[1].estoque" == 7

# item sem estoque derruba a venda inteira: o outro item também não baixa
POST {{base}}/loja/venda
Content-Type: application/json
{"itens": [{"codigo": 5001, "quantidade": 1}, {"codigo": 5002, "quantidade": 100}]}
HTTP 409
[Asserts]
body == "{\"erro\":\"Estoque insuficiente para o produto 5002\"}"

GET {{base}}/loja/produto/5001/estoque
HTTP 200
[Asserts]
jsonpath "$.estoque" == 13

GET {{base}}/loja/produto/5002/estoque
HTTP 200
[Asserts]
jsonpath "$.estoque" == 7

# Duas parcelas de cinco excedem o estoque de oito do mesmo produto.
POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 123, "preco": 10}
HTTP 201

PUT {{base}}/loja/produto/123/entrada
Content-Type: application/json
{"quantidade": 8}
HTTP 200

POST {{base}}/loja/venda
Content-Type: application/json
{"itens": [{"codigo": 123, "quantidade": 5}, {"codigo": 123, "quantidade": 5}]}
HTTP 409
[Asserts]
body == "{\"erro\":\"Estoque insuficiente para o produto 123\"}"

GET {{base}}/loja/produto/123/estoque
HTTP 200
[Asserts]
jsonpath "$.estoque" == 8

POST {{base}}/loja/venda
Content-Type: application/json
{"itens": [{"codigo": 5001, "quantidade": 1}, {"codigo": 123, "quantidade": 5}, {"codigo": 123, "quantidade": 5}]}
HTTP 409
[Asserts]
body == "{\"erro\":\"Estoque insuficiente para o produto 123\"}"

GET {{base}}/loja/produto/123/estoque
HTTP 200
[Asserts]
jsonpath "$.estoque" == 8

GET {{base}}/loja/produto/5001/estoque
HTTP 200
[Asserts]
jsonpath "$.estoque" == 13
