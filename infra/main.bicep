
targetScope = 'resourceGroup'

@description('Region de los recursos de TiendaPC')
param location string = 'northcentralus'

@description('Nombre unico de la cuenta de almacenamiento')
param storageAccountName string = 'stpc${uniqueString(resourceGroup().id)}'

@description('Nombre de la cola de mensajes')
param queueName string = 'pedidos-creados'

resource storageAccount 'Microsoft.Storage/storageAccounts@2023-05-01' = {
  name: storageAccountName
  location: location
  kind: 'StorageV2'

  sku: {
    name: 'Standard_LRS'
  }

  properties: {
    accessTier: 'Hot'
    supportsHttpsTrafficOnly: true
    minimumTlsVersion: 'TLS1_2'
    allowBlobPublicAccess: false
    allowSharedKeyAccess: false
    publicNetworkAccess: 'Enabled'
  }

  tags: {
    Proyecto: 'TiendaPC'
    Evaluacion: 'EP3'
    Entorno: 'Desarrollo'
    Institucion: 'DuocUC'
  }
}

resource queueService 'Microsoft.Storage/storageAccounts/queueServices@2023-05-01' = {
  name: 'default'
  parent: storageAccount

  properties: {}
}

resource pedidosQueue 'Microsoft.Storage/storageAccounts/queueServices/queues@2023-05-01' = {
  name: queueName
  parent: queueService

  properties: {
    metadata: {
      proyecto: 'tiendapc'
      evento: 'pedido-creado'
    }
  }
}

output storageName string = storageAccount.name
output queueStorageEndpoint string = storageAccount.properties.primaryEndpoints.queue
output queueCreated string = pedidosQueue.name
output queueResourceId string = pedidosQueue.id
