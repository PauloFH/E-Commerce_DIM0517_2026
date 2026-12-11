POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 4001, "preco": 10}
HTTP 201

PUT {{base}}/loja/produto/4001/entrada
Content-Type: application/json
{"quantidade": 15}
HTTP 200

PUT {{base}}/loja/produto/4001/saida
Content-Type: application/json
{"quantidade": 10}
HTTP 200
[Asserts]
jsonpath "$.codigo" == 4001
jsonpath "$.estoque" == 5

# acima do estoque: 409 com o corpo exato, sem alterar o saldo
PUT {{base}}/loja/produto/4001/saida
Content-Type: application/json
{"quantidade": 10}
HTTP 409
[Asserts]
body == "{\"erro\":\"Estoque insuficiente para o produto 4001\"}"

GET {{base}}/loja/produto/4001/estoque
HTTP 200
[Asserts]
jsonpath "$.estoque" == 5
